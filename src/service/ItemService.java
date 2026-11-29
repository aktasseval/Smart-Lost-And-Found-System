package service;

import exceptions.AlreadyDeliveredException;
import exceptions.InvalidItemException;
import exceptions.ItemNotFoundException;
import model.FoundItem;
import model.ItemRecord;
import model.LostItem;
import model.Match;
import repository.Repository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ItemService {

    // composition: servis, repository'leri kendi içinde tutuyor
    private final Repository<LostItem> lostRepo = new Repository<>();
    private final Repository<FoundItem> foundRepo = new Repository<>();
    private final List<Match> matches = new ArrayList<>();
    private final Set<String> matchKeys = new HashSet<>();
    private final MatchingService matcher = new MatchingService();
    private boolean unsaved = false;

    public synchronized LostItem addLost(String name, String category, String color, String location,
                                         String description, String owner, String contact)
            throws InvalidItemException {
        LostItem item = new LostItem(name, category, color, location, description, owner, contact);
        lostRepo.add(item);
        unsaved = true;
        return item;
    }

    public synchronized FoundItem addFound(String name, String category, String color, String location,
                                           String description, String finder, String unit)
            throws InvalidItemException {
        FoundItem item = new FoundItem(name, category, color, location, description, finder, unit);
        foundRepo.add(item);
        unsaved = true;
        return item;
    }

    public LostItem findLost(int id) throws ItemNotFoundException {
        return lostRepo.findById(id);
    }

    public FoundItem findFound(int id) throws ItemNotFoundException {
        return foundRepo.findById(id);
    }

    // kayıp ve bulunan ID aralıkları ayrı ama garanti olmadığı için ikisine de bakıyoruz
    public synchronized List<ItemRecord> findById(int id) throws ItemNotFoundException {
        List<ItemRecord> result = new ArrayList<>();
        try {
            result.add(lostRepo.findById(id));
        } catch (ItemNotFoundException ignored) {
            // kayıp listesinde yok, bulunanlara bakacağız
        }
        try {
            result.add(foundRepo.findById(id));
        } catch (ItemNotFoundException ignored) {
            // bulunanlarda da yoksa aşağıda hata fırlatılır
        }
        if (result.isEmpty()) {
            throw new ItemNotFoundException(id);
        }
        return result;
    }

    public synchronized List<ItemRecord> searchByKeyword(String keyword) {
        String key = MatchingService.normalize(keyword);
        List<ItemRecord> result = new ArrayList<>();
        if (key.isEmpty()) {
            return result;
        }
        List<ItemRecord> all = new ArrayList<>(lostRepo.getAll());
        all.addAll(foundRepo.getAll());
        for (ItemRecord r : all) {
            String text = MatchingService.normalize(
                    r.getName() + " " + r.getDescription() + " " + r.getColor() + " " + r.getCategory());
            if (text.contains(key)) {
                result.add(r);
            }
        }
        return result;
    }

    // Yeni bulunan eşleşmeleri döndürür. Daha önce eklenmiş çift tekrar eklenmez.
    // synchronized: hem ana menü hem arka plan thread'i çağırabiliyor.
    public synchronized List<Match> runMatching() {
        List<Match> candidates = matcher.findMatches(lostRepo.getAll(), foundRepo.getAll());
        List<Match> fresh = new ArrayList<>();

        for (Match m : candidates) {
            if (matchKeys.add(m.getKey())) {
                matches.add(m);
                fresh.add(m);
            }
        }

        if (!fresh.isEmpty()) {
            matches.sort(MatchingService.BY_SCORE);
            unsaved = true;
        }
        return fresh;
    }

    // lostId 0 verilirse sadece bulunan eşya teslim edilmiş sayılır
    public synchronized void deliver(int foundId, int lostId)
            throws ItemNotFoundException, AlreadyDeliveredException {
        FoundItem found = foundRepo.findById(foundId);
        LostItem lost = lostId > 0 ? lostRepo.findById(lostId) : null;

        // hiçbir şeyi değiştirmeden önce iki tarafı da kontrol et
        if (found.getStatus() == ItemRecord.Status.DELIVERED) {
            throw new AlreadyDeliveredException(foundId);
        }
        if (lost != null && lost.getStatus() == ItemRecord.Status.DELIVERED) {
            throw new AlreadyDeliveredException(lostId);
        }

        found.setStatus(ItemRecord.Status.DELIVERED);
        if (lost != null) {
            lost.setStatus(ItemRecord.Status.DELIVERED);
        }

        for (Match m : matches) {
            if (m.getStatus() != Match.Status.ACTIVE) {
                continue;
            }
            boolean foundGone = m.getFoundId() == foundId;
            boolean lostGone = lost != null && m.getLostId() == lostId;
            if (foundGone && lostGone) {
                m.setStatus(Match.Status.DELIVERED);   // geçmişte kalsın
            } else if (foundGone || lostGone) {
                m.setStatus(Match.Status.CLOSED);      // artık öneri değil
            }
        }
        unsaved = true;
    }

    public synchronized List<LostItem> getLostItems() {
        return lostRepo.getAll();
    }

    public synchronized List<FoundItem> getFoundItems() {
        return foundRepo.getAll();
    }

    public synchronized List<Match> getMatches() {
        return new ArrayList<>(matches);
    }

    // dosyadan okunanları sisteme koyar, atlanan (çakışan) kayıt sayısını döndürür
    public synchronized int restore(List<LostItem> lostItems, List<FoundItem> foundItems, List<Match> loaded) {
        int skipped = 0;
        for (LostItem l : lostItems) {
            try {
                lostRepo.add(l);
            } catch (InvalidItemException e) {
                skipped++;
            }
        }
        for (FoundItem f : foundItems) {
            try {
                foundRepo.add(f);
            } catch (InvalidItemException e) {
                skipped++;
            }
        }
        for (Match m : loaded) {
            if (matchKeys.add(m.getKey())) {
                matches.add(m);
            } else {
                skipped++;
            }
        }
        matches.sort(MatchingService.BY_SCORE);
        unsaved = false;
        return skipped;
    }

    public synchronized boolean hasUnsavedChanges() {
        return unsaved;
    }

    public synchronized void markSaved() {
        unsaved = false;
    }
}
