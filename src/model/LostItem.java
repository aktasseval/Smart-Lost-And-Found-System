package model;

import exceptions.InvalidItemException;

import java.time.LocalDate;

public class LostItem extends ItemRecord {

    private static int lastId = 1000;

    private final String ownerName;
    private final String contact;

    // yeni kayıt: ID otomatik verilir
    public LostItem(String name, String category, String color, String location,
                    String description, String ownerName, String contact)
            throws InvalidItemException {
        this(nextId(), name, category, color, location, description, LocalDate.now(), ownerName, contact);
    }

    // dosyadan yükleme: ID ve tarih hazır gelir
    public LostItem(int id, String name, String category, String color, String location,
                    String description, LocalDate reportDate, String ownerName, String contact)
            throws InvalidItemException {
        super(id, name, category, color, location, description, reportDate);
        this.ownerName = requireText(ownerName, "kaybeden kişi");
        this.contact = requireText(contact, "iletişim bilgisi");
        syncCounter(id);
    }

    public static synchronized int nextId() {
        return ++lastId;
    }

    // dosyadan yüklenen en büyük ID'nin üstünden devam etmek için
    private static synchronized void syncCounter(int id) {
        if (id > lastId) {
            lastId = id;
        }
    }

    public String getOwnerName() { return ownerName; }
    public String getContact() { return contact; }

    @Override
    public void displayInfo() {
        System.out.println("[KAYIP #" + getId() + "] " + getName() + " (" + getCategory() + ")");
        System.out.println("   Renk: " + getColor() + " | Konum: " + getLocation());
        if (!getDescription().isEmpty()) {
            System.out.println("   Açıklama: " + getDescription());
        }
        System.out.println("   Kaybeden: " + ownerName + " (" + contact + ")");
        System.out.println("   Tarih: " + getReportDate().format(DATE_FORMAT) + " | Durum: " + getStatus().getLabel());
    }
}
