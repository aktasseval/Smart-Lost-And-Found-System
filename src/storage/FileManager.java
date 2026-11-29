package storage;

import exceptions.InvalidItemException;
import model.FoundItem;
import model.ItemRecord;
import model.LostItem;
import model.Match;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FileManager {

    private static final String LOST_FILE = "lost_items.txt";
    private static final String FOUND_FILE = "found_items.txt";
    private static final String MATCH_FILE = "matches.txt";

    private final Path dir;

    public FileManager(String dirName) {
        this.dir = Paths.get(dirName);
    }

    // ---------- okuma ----------

    public List<LostItem> loadLostItems() {
        List<LostItem> list = new ArrayList<>();
        for (List<String> f : readRecords(LOST_FILE, 9)) {
            try {
                list.add(new LostItem(
                        Integer.parseInt(f.get(0)), f.get(1), f.get(2), f.get(3), f.get(4), f.get(5),
                        LocalDate.parse(f.get(6), ItemRecord.DATE_FORMAT), f.get(8), f.get(9)));
                list.get(list.size() - 1).setStatus(ItemRecord.Status.valueOf(f.get(7)));
            } catch (InvalidItemException | RuntimeException e) {
                warn(LOST_FILE, f.get(0), e);
            }
        }
        return list;
    }

    public List<FoundItem> loadFoundItems() {
        List<FoundItem> list = new ArrayList<>();
        for (List<String> f : readRecords(FOUND_FILE, 9)) {
            try {
                list.add(new FoundItem(
                        Integer.parseInt(f.get(0)), f.get(1), f.get(2), f.get(3), f.get(4), f.get(5),
                        LocalDate.parse(f.get(6), ItemRecord.DATE_FORMAT), f.get(8), f.get(9)));
                list.get(list.size() - 1).setStatus(ItemRecord.Status.valueOf(f.get(7)));
            } catch (InvalidItemException | RuntimeException e) {
                warn(FOUND_FILE, f.get(0), e);
            }
        }
        return list;
    }

    public List<Match> loadMatches() {
        List<Match> list = new ArrayList<>();
        for (List<String> f : readRecords(MATCH_FILE, 7)) {
            try {
                list.add(new Match(
                        Integer.parseInt(f.get(0)), Integer.parseInt(f.get(1)),
                        Integer.parseInt(f.get(2)), Integer.parseInt(f.get(3)),
                        Integer.parseInt(f.get(4)), Integer.parseInt(f.get(5)),
                        LocalDate.parse(f.get(6), ItemRecord.DATE_FORMAT),
                        Match.Status.valueOf(f.get(7))));
            } catch (RuntimeException e) {
                warn(MATCH_FILE, f.get(0), e);
            }
        }
        return list;
    }

    // Dosyadaki her satırı alanlarına ayırır. Bozuk (eksik alanlı) satırlar atlanır.
    // lastIndex: o satırda olması gereken en büyük alan indeksi
    private List<List<String>> readRecords(String fileName, int lastIndex) {
        List<List<String>> records = new ArrayList<>();
        Path path = dir.resolve(fileName);

        try {
            if (Files.notExists(path)) {
                Files.createDirectories(dir);
                Files.createFile(path);
                return records;
            }
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                List<String> fields = splitLine(line);
                if (fields.size() != lastIndex + 1) {
                    System.out.println("[UYARI] " + fileName + ": bozuk satır atlandı.");
                    continue;
                }
                records.add(fields);
            }
        } catch (IOException e) {
            System.out.println("[UYARI] " + fileName + " okunamadı: " + e.getMessage());
        }
        return records;
    }

    private void warn(String file, String id, Exception e) {
        System.out.println("[UYARI] " + file + " (" + id + ") yüklenemedi: " + e.getMessage());
    }

    // ---------- yazma ----------

    public void saveAll(List<LostItem> lost, List<FoundItem> found, List<Match> matches) throws IOException {
        Files.createDirectories(dir);

        List<String> lostLines = new ArrayList<>();
        for (LostItem l : lost) {
            lostLines.add(join(String.valueOf(l.getId()), l.getName(), l.getCategory(), l.getColor(),
                    l.getLocation(), l.getDescription(), l.getReportDate().format(ItemRecord.DATE_FORMAT),
                    l.getStatus().name(), l.getOwnerName(), l.getContact()));
        }

        List<String> foundLines = new ArrayList<>();
        for (FoundItem f : found) {
            foundLines.add(join(String.valueOf(f.getId()), f.getName(), f.getCategory(), f.getColor(),
                    f.getLocation(), f.getDescription(), f.getReportDate().format(ItemRecord.DATE_FORMAT),
                    f.getStatus().name(), f.getFinderName(), f.getHandedToUnit()));
        }

        List<String> matchLines = new ArrayList<>();
        for (Match m : matches) {
            Match.Detail d = m.getDetail();
            matchLines.add(join(String.valueOf(m.getLostId()), String.valueOf(m.getFoundId()),
                    String.valueOf(d.getCategoryPts()), String.valueOf(d.getColorPts()),
                    String.valueOf(d.getLocationPts()), String.valueOf(d.getNamePts()),
                    m.getCreatedAt().format(ItemRecord.DATE_FORMAT), m.getStatus().name()));
        }

        writeFile(LOST_FILE, lostLines);
        writeFile(FOUND_FILE, foundLines);
        writeFile(MATCH_FILE, matchLines);
    }

    // önce geçici dosyaya yazıp sonra yer değiştiriyoruz, yazarken hata olursa eski dosya bozulmasın
    private void writeFile(String fileName, List<String> lines) throws IOException {
        Path target = dir.resolve(fileName);
        Path temp = dir.resolve(fileName + ".tmp");
        Files.write(temp, lines, StandardCharsets.UTF_8);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    // ---------- '|' ayıracı için kaçış ----------

    private static String join(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(escape(fields[i]));
        }
        return sb.toString();
    }

    static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '|':  sb.append("\\|");  break;
                case '\n': sb.append("\\n");  break;
                case '\r': break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }

    static List<String> splitLine(String line) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\' && i + 1 < line.length()) {
                char next = line.charAt(++i);
                current.append(next == 'n' ? '\n' : next);
            } else if (c == '|') {
                parts.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        parts.add(current.toString());
        return parts;
    }
}
