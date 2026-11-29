package app;

import exceptions.AlreadyDeliveredException;
import exceptions.InvalidItemException;
import exceptions.ItemNotFoundException;
import model.FoundItem;
import model.ItemRecord;
import model.LostItem;
import model.Match;
import service.ItemService;
import service.MatchingService;
import service.StatisticsService;
import storage.FileManager;
import threading.AutoMatchingThread;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final ItemService service = new ItemService();
    private static final StatisticsService stats = new StatisticsService(service);
    private static final FileManager fileManager = new FileManager("data");

    public static void main(String[] args) {
        loadData();

        AutoMatchingThread watcher = new AutoMatchingThread(service, 30_000);
        watcher.start();

        try {
            boolean running = true;
            while (running) {
                printMenu();
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1": reportLost(); break;
                    case "2": reportFound(); break;
                    case "3": listAll(); break;
                    case "4": search(); break;
                    case "5": runMatching(); break;
                    case "6": showMatches(); break;
                    case "7": deliver(); break;
                    case "8": System.out.println(stats.buildReport()); break;
                    case "9": saveAll(); break;
                    case "0": running = !confirmExit(); break;
                    default: System.out.println("Geçersiz seçim, 0-9 arası bir sayı girin.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nGirdi kapandı, program sonlandırılıyor.");
        } finally {
            watcher.shutdown();
            scanner.close();
        }
    }

    // ---------- menü ----------

    private static void printMenu() {
        System.out.println();
        System.out.println("===================================");
        System.out.println("     KAMPÜS KAYIP EŞYA SİSTEMİ");
        System.out.println("===================================");
        System.out.println("1 - Kayıp eşya bildir");
        System.out.println("2 - Bulunan eşya kaydet");
        System.out.println("3 - Tüm kayıtları listele");
        System.out.println("4 - Eşya ara");
        System.out.println("5 - Akıllı eşleştirme yap");
        System.out.println("6 - Eşleşmeleri görüntüle");
        System.out.println("7 - Eşya teslim işlemi");
        System.out.println("8 - İstatistikleri görüntüle");
        System.out.println("9 - Kayıtları dosyaya kaydet");
        System.out.println("0 - Çıkış");
        System.out.println("===================================");
        System.out.print("Seçiminiz: ");
    }

    private static void loadData() {
        List<LostItem> lost = fileManager.loadLostItems();
        List<FoundItem> found = fileManager.loadFoundItems();
        List<Match> matches = fileManager.loadMatches();
        int skipped = service.restore(lost, found, matches);

        System.out.println("Dosyalardan yüklendi: " + lost.size() + " kayıp, "
                + found.size() + " bulunan, " + matches.size() + " eşleşme.");
        if (skipped > 0) {
            System.out.println("[UYARI] " + skipped + " kayıt ID çakışması yüzünden atlandı.");
        }
    }

    // ---------- işlemler ----------

    private static void reportLost() {
        System.out.println("\n--- Kayıp eşya bildirimi ---");
        String name = ask("Eşya adı: ");
        String category = choose("Kategori", ItemRecord.CATEGORIES);
        String color = ask("Renk: ");
        String location = choose("Kaybedilen konum", ItemRecord.LOCATIONS);
        String description = ask("Açıklama (boş bırakılabilir): ");
        String owner = ask("Adınız: ");
        String contact = ask("İletişim (telefon / e-posta): ");

        try {
            LostItem item = service.addLost(name, category, color, location, description, owner, contact);
            System.out.println("Kayıp bildirimi alındı. ID: " + item.getId());
        } catch (InvalidItemException e) {
            System.out.println("Kayıt oluşturulamadı: " + e.getMessage());
        }
    }

    private static void reportFound() {
        System.out.println("\n--- Bulunan eşya kaydı ---");
        String name = ask("Eşya adı: ");
        String category = choose("Kategori", ItemRecord.CATEGORIES);
        String color = ask("Renk: ");
        String location = choose("Bulunduğu konum", ItemRecord.LOCATIONS);
        String description = ask("Açıklama (boş bırakılabilir): ");
        String finder = ask("Bulan kişinin adı: ");
        String unit = choose("Teslim edilen birim", FoundItem.UNITS);

        try {
            FoundItem item = service.addFound(name, category, color, location, description, finder, unit);
            System.out.println("Bulunan eşya kaydedildi. ID: " + item.getId());
        } catch (InvalidItemException e) {
            System.out.println("Kayıt oluşturulamadı: " + e.getMessage());
        }
    }

    private static void listAll() {
        List<LostItem> lost = service.getLostItems();
        List<FoundItem> found = service.getFoundItems();

        System.out.println("\n=== KAYIP EŞYALAR (" + lost.size() + ") ===");
        for (LostItem l : lost) {
            l.displayInfo();
        }
        System.out.println("\n=== BULUNAN EŞYALAR (" + found.size() + ") ===");
        for (FoundItem f : found) {
            f.displayInfo();
        }
    }

    private static void search() {
        System.out.println("\n1 - ID ile ara");
        System.out.println("2 - Kelime ile ara (ad, renk, açıklama)");
        String choice = ask("Seçim: ");

        if (choice.equals("1")) {
            int id = readInt("Aranan ID: ");
            try {
                for (ItemRecord r : service.findById(id)) {
                    r.displayInfo();
                }
            } catch (ItemNotFoundException e) {
                System.out.println("Hata: " + e.getMessage());
            }
        } else if (choice.equals("2")) {
            List<ItemRecord> found = service.searchByKeyword(ask("Aranacak kelime: "));
            if (found.isEmpty()) {
                System.out.println("Sonuç bulunamadı.");
            }
            for (ItemRecord r : found) {
                r.displayInfo();
            }
        } else {
            System.out.println("Geçersiz seçim.");
        }
    }

    private static void runMatching() {
        List<Match> fresh = service.runMatching();
        if (fresh.isEmpty()) {
            System.out.println("Yeni eşleşme bulunamadı.");
            return;
        }
        System.out.println(fresh.size() + " yeni eşleşme bulundu:");
        for (Match m : fresh) {
            printMatch(m);
        }
    }

    private static void showMatches() {
        List<Match> matches = service.getMatches();
        if (matches.isEmpty()) {
            System.out.println("Henüz eşleşme yok. Önce 5 numaralı seçeneği deneyin.");
            return;
        }
        for (Match m : matches) {
            printMatch(m);
        }
    }

    private static void printMatch(Match m) {
        String lostText;
        try {
            lostText = shortText(service.findLost(m.getLostId()));
        } catch (ItemNotFoundException e) {
            lostText = "(kayıt bulunamadı)";
        }

        String foundText;
        try {
            foundText = shortText(service.findFound(m.getFoundId()));
        } catch (ItemNotFoundException e) {
            foundText = "(kayıt bulunamadı)";
        }

        System.out.println("----------------------------------------");
        System.out.println(m.getScore() + " / 100  " + MatchingService.levelOf(m.getScore()));
        System.out.println("Kayıp   : " + lostText);
        System.out.println("Bulunan : " + foundText);
        System.out.println(m.getDetail().getExplanation());
        System.out.println("Durum: " + m.getStatus().getLabel()
                + " | Tarih: " + m.getCreatedAt().format(ItemRecord.DATE_FORMAT));
    }

    private static String shortText(ItemRecord r) {
        return "[" + r.getId() + "] " + r.getName() + " - "
                + r.getColor() + " · " + r.getCategory() + " · " + r.getLocation();
    }

    private static void deliver() {
        System.out.println("\n--- Teslim işlemi ---");
        int foundId = readInt("Teslim edilen bulunan eşya ID: ");
        int lostId = readInt("Teslim alan kişinin kayıp bildirim ID (yoksa 0): ");

        try {
            service.deliver(foundId, lostId);
            System.out.println("Teslim işlemi tamamlandı.");
        } catch (ItemNotFoundException | AlreadyDeliveredException e) {
            System.out.println("Teslim yapılamadı: " + e.getMessage());
        }
    }

    private static void saveAll() {
        try {
            fileManager.saveAll(service.getLostItems(), service.getFoundItems(), service.getMatches());
            service.markSaved();
            System.out.println("Kayıtlar data/ klasörüne kaydedildi.");
        } catch (IOException e) {
            System.out.println("Kaydedilemedi: " + e.getMessage());
        }
    }

    private static boolean confirmExit() {
        if (service.hasUnsavedChanges()) {
            String answer = ask("Kaydedilmemiş değişiklikler var. Kaydedilsin mi? (E/H): ");
            if (answer.equalsIgnoreCase("E")) {
                saveAll();
            }
        }
        System.out.println("Çıkılıyor...");
        return true;
    }

    // ---------- girdi yardımcıları ----------

    private static String ask(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            String text = ask(prompt);
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("Lütfen sayı girin.");
            }
        }
    }

    private static String choose(String title, String[] options) {
        System.out.println(title + ":");
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + (i + 1) + " - " + options[i]);
        }
        while (true) {
            int n = readInt("Seçiminiz (1-" + options.length + "): ");
            if (n >= 1 && n <= options.length) {
                return options[n - 1];
            }
            System.out.println("Listede olmayan bir numara girdiniz.");
        }
    }
}
