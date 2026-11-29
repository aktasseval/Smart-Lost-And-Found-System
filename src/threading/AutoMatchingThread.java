package threading;

import model.Match;
import service.ItemService;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AutoMatchingThread extends Thread {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ItemService service;
    private final long intervalMs;
    private volatile boolean running = true;

    public AutoMatchingThread(ItemService service, long intervalMs) {
        super("auto-matching");
        this.service = service;
        this.intervalMs = intervalMs;
        setDaemon(true);   // ana program çökerse JVM bu thread yüzünden açık kalmasın
    }

    @Override
    public void run() {
        System.out.println("[SİSTEM] Otomatik kontrol başladı.");
        while (running) {
            scan();
            try {
                Thread.sleep(intervalMs);
            } catch (InterruptedException e) {
                break;   // shutdown() çağrıldı
            }
        }
        System.out.println("[SİSTEM] Otomatik kontrol durduruldu.");
    }

    private void scan() {
        System.out.println("[" + now() + "] Kayıtlar taranıyor...");
        try {
            List<Match> fresh = service.runMatching();
            if (fresh.isEmpty()) {
                System.out.println("[" + now() + "] Yeni eşleşme bulunamadı.");
                return;
            }
            for (Match m : fresh) {
                System.out.println("[" + now() + "] Yeni eşleşme bulundu!");
                System.out.println("Kayıp ID: " + m.getLostId());
                System.out.println("Bulunan ID: " + m.getFoundId());
                System.out.println("Eşleşme: %" + m.getScore());
            }
        } catch (RuntimeException e) {
            // beklenmedik bir hata thread'i öldürmesin
            System.out.println("[" + now() + "] Tarama sırasında hata: " + e.getMessage());
        }
    }

    private String now() {
        return LocalTime.now().format(TIME);
    }

    public void shutdown() {
        running = false;
        interrupt();
        try {
            join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
