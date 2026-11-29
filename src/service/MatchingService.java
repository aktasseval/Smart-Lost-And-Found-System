package service;

import interfaces.Matchable;
import model.FoundItem;
import model.ItemRecord;
import model.LostItem;
import model.Match;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MatchingService implements Matchable {

    public static final int CATEGORY_POINTS = 40;
    public static final int COLOR_POINTS = 20;
    public static final int LOCATION_POINTS = 25;
    public static final int NAME_POINTS = 15;

    public static final int HIGH_SCORE = 80;
    public static final int MIN_SCORE = 60;

    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    // yüksek puan önce, puanlar eşitse kayıp ID'si küçük olan önce
    public static final Comparator<Match> BY_SCORE =
            Comparator.comparingInt(Match::getScore).reversed().thenComparingInt(Match::getLostId);

    // Büyük/küçük harf ve i/ı farkını ortadan kaldırır: "AIRPODS" ile "AirPods" aynı olsun
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.trim().toLowerCase(TR).replace('ı', 'i').replaceAll("\\s+", " ");
    }

    // sırayla: kategori, renk, konum, isim puanı
    public int[] breakdown(LostItem lost, FoundItem found) {
        int[] parts = new int[4];

        // kategori farklıysa hiç puan verme, eşleşme tamamen engellenir
        if (!normalize(lost.getCategory()).equals(normalize(found.getCategory()))) {
            return parts;
        }
        parts[0] = CATEGORY_POINTS;

        if (normalize(lost.getColor()).equals(normalize(found.getColor()))) {
            parts[1] = COLOR_POINTS;
        }
        if (normalize(lost.getLocation()).equals(normalize(found.getLocation()))) {
            parts[2] = LOCATION_POINTS;
        }
        if (shareWord(lost.getName(), found.getName())) {
            parts[3] = NAME_POINTS;
        }
        return parts;
    }

    @Override
    public int calculateScore(LostItem lost, FoundItem found) {
        int total = 0;
        for (int p : breakdown(lost, found)) {
            total += p;
        }
        return Math.min(100, total);
    }

    // sadece aktif kayıtları karşılaştırır, 60 ve üstünü puana göre sıralı döndürür
    public List<Match> findMatches(List<LostItem> lostItems, List<FoundItem> foundItems) {
        List<Match> result = new ArrayList<>();

        for (LostItem lost : lostItems) {
            if (lost.getStatus() != ItemRecord.Status.ACTIVE) {
                continue;
            }
            for (FoundItem found : foundItems) {
                if (found.getStatus() != ItemRecord.Status.ACTIVE) {
                    continue;
                }
                int[] p = breakdown(lost, found);
                int total = p[0] + p[1] + p[2] + p[3];
                if (total >= MIN_SCORE) {
                    result.add(new Match(lost.getId(), found.getId(), p[0], p[1], p[2], p[3]));
                }
            }
        }

        result.sort(BY_SCORE);
        return result;
    }

    public static String levelOf(int score) {
        if (score >= HIGH_SCORE) {
            return "Yüksek olasılıklı eşleşme";
        } else if (score >= MIN_SCORE) {
            return "Olası eşleşme";
        }
        return "Eşleşme önerilmez";
    }

    private boolean shareWord(String nameA, String nameB) {
        List<String> a = words(nameA);
        List<String> b = words(nameB);
        for (String x : a) {
            for (String y : b) {
                if (similarWord(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    private List<String> words(String text) {
        List<String> list = new ArrayList<>();
        for (String w : normalize(text).split("[^\\p{L}\\p{N}]+")) {
            if (w.length() >= 2) {
                list.add(w);
            }
        }
        return list;
    }

    // "telefon" / "telefonu" gibi ek almış halleri de yakalasın diye basit bir ön ek kontrolü
    private boolean similarWord(String x, String y) {
        if (x.equals(y)) {
            return true;
        }
        int shorter = Math.min(x.length(), y.length());
        return shorter >= 4 && (x.startsWith(y) || y.startsWith(x));
    }
}
