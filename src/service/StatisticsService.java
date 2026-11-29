package service;

import model.FoundItem;
import model.ItemRecord;
import model.LostItem;
import model.Match;

import java.util.List;

public class StatisticsService {

    private final ItemService service;

    public StatisticsService(ItemService service) {
        this.service = service;
    }

    public String buildReport() {
        List<LostItem> lost = service.getLostItems();
        List<FoundItem> found = service.getFoundItems();
        List<Match> matches = service.getMatches();

        int activeLost = 0;
        for (LostItem l : lost) {
            if (l.getStatus() == ItemRecord.Status.ACTIVE) {
                activeLost++;
            }
        }

        int deliveredFound = 0;
        for (FoundItem f : found) {
            if (f.getStatus() == ItemRecord.Status.DELIVERED) {
                deliveredFound++;
            }
        }

        int high = 0;
        int possible = 0;
        for (Match m : matches) {
            if (m.getStatus() != Match.Status.ACTIVE) {
                continue;
            }
            if (m.getScore() >= MatchingService.HIGH_SCORE) {
                high++;
            } else {
                possible++;
            }
        }

        // her kategori ve konum için sayaç tutan diziler
        int[] categoryCount = new int[ItemRecord.CATEGORIES.length];
        for (LostItem l : lost) {
            int i = indexOf(ItemRecord.CATEGORIES, l.getCategory());
            if (i >= 0) {
                categoryCount[i]++;
            }
        }

        int[] locationCount = new int[ItemRecord.LOCATIONS.length];
        for (LostItem l : lost) {
            int i = indexOf(ItemRecord.LOCATIONS, l.getLocation());
            if (i >= 0) {
                locationCount[i]++;
            }
        }
        for (FoundItem f : found) {
            int i = indexOf(ItemRecord.LOCATIONS, f.getLocation());
            if (i >= 0) {
                locationCount[i]++;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("========== İSTATİSTİKLER ==========\n\n");
        sb.append(String.format("Toplam kayıp bildirim      : %d%n", lost.size()));
        sb.append(String.format("Toplam bulunan eşya        : %d%n", found.size()));
        sb.append(String.format("Aktif kayıp bildirim       : %d%n", activeLost));
        sb.append(String.format("Teslim edilen eşya         : %d%n%n", deliveredFound));
        sb.append(String.format("Yüksek puanlı eşleşme      : %d%n", high));
        sb.append(String.format("Olası eşleşme              : %d%n%n", possible));
        sb.append(String.format("En çok kaybolan kategori   : %s%n", topOf(ItemRecord.CATEGORIES, categoryCount)));
        sb.append(String.format("En çok bildirim konumu     : %s%n", topOf(ItemRecord.LOCATIONS, locationCount)));
        sb.append("===================================");
        return sb.toString();
    }

    private int indexOf(String[] options, String value) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(value)) {
                return i;
            }
        }
        return -1;
    }

    // en büyük sayaç; eşitlikte listede önce gelen seçilir
    private String topOf(String[] names, int[] counts) {
        int best = -1;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0 && (best == -1 || counts[i] > counts[best])) {
                best = i;
            }
        }
        return best == -1 ? "-" : names[best];
    }
}
