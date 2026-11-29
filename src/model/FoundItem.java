package model;

import exceptions.InvalidItemException;

import java.time.LocalDate;

public class FoundItem extends ItemRecord {

    public static final String[] UNITS = {
        "Güvenlik Birimi", "Kütüphane Danışma", "Öğrenci İşleri"
    };

    private static int lastId = 2000;

    private final String finderName;
    private final String handedToUnit;

    public FoundItem(String name, String category, String color, String location,
                     String description, String finderName, String handedToUnit)
            throws InvalidItemException {
        this(nextId(), name, category, color, location, description, LocalDate.now(), finderName, handedToUnit);
    }

    public FoundItem(int id, String name, String category, String color, String location,
                     String description, LocalDate reportDate, String finderName, String handedToUnit)
            throws InvalidItemException {
        super(id, name, category, color, location, description, reportDate);
        this.finderName = requireText(finderName, "bulan kişi");
        this.handedToUnit = requireText(handedToUnit, "teslim edilen birim");
        syncCounter(id);
    }

    public static synchronized int nextId() {
        return ++lastId;
    }

    private static synchronized void syncCounter(int id) {
        if (id > lastId) {
            lastId = id;
        }
    }

    public String getFinderName() { return finderName; }
    public String getHandedToUnit() { return handedToUnit; }

    @Override
    public void displayInfo() {
        System.out.println("[BULUNAN #" + getId() + "] " + getName() + " (" + getCategory() + ")");
        System.out.println("   Renk: " + getColor() + " | Bulunduğu yer: " + getLocation());
        if (!getDescription().isEmpty()) {
            System.out.println("   Açıklama: " + getDescription());
        }
        System.out.println("   Bulan: " + finderName + " | Teslim birimi: " + handedToUnit);
        System.out.println("   Tarih: " + getReportDate().format(DATE_FORMAT) + " | Durum: " + getStatus().getLabel());
    }
}
