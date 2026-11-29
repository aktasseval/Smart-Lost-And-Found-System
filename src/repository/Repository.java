package repository;

import exceptions.InvalidItemException;
import exceptions.ItemNotFoundException;
import model.ItemRecord;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Repository<T extends ItemRecord> {

    private final List<T> items = new ArrayList<>();
    private final Map<Integer, T> index = new HashMap<>();   // ID ile hızlı erişim için

    public synchronized void add(T item) throws InvalidItemException {
        if (item == null) {
            throw new InvalidItemException("Boş kayıt eklenemez.");
        }
        if (index.containsKey(item.getId())) {
            throw new InvalidItemException("Bu ID zaten kayıtlı: " + item.getId());
        }
        items.add(item);
        index.put(item.getId(), item);
    }

    public synchronized T remove(int id) throws ItemNotFoundException {
        T item = index.remove(id);
        if (item == null) {
            throw new ItemNotFoundException(id);
        }
        items.remove(item);
        return item;
    }

    public synchronized T findById(int id) throws ItemNotFoundException {
        T item = index.get(id);
        if (item == null) {
            throw new ItemNotFoundException(id);
        }
        return item;
    }

    // dışarıya kopya veriyoruz, thread tarama yaparken liste değişirse sorun çıkmasın
    public synchronized List<T> getAll() {
        return new ArrayList<>(items);
    }

    public synchronized int size() {
        return items.size();
    }
}
