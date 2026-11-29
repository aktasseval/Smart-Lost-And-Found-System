package model;

import exceptions.InvalidItemException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public abstract class ItemRecord {

    public enum Status {
        ACTIVE("Aktif"),
        DELIVERED("Teslim edildi");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public static final String[] CATEGORIES = {
        "Elektronik", "Cüzdan/Kart", "Anahtar", "Giyim", "Kitap/Kırtasiye", "Aksesuar", "Diğer"
    };

    public static final String[] LOCATIONS = {
        "Kütüphane", "Kantin", "Yurt", "Amfi", "Spor Salonu", "Laboratuvar", "Otopark", "Diğer"
    };

    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final int id;
    private String name;
    private String category;
    private String color;
    private String location;
    private String description;
    private final LocalDate reportDate;
    private Status status = Status.ACTIVE;

    protected ItemRecord(int id, String name, String category, String color,
                         String location, String description, LocalDate reportDate)
            throws InvalidItemException {
        if (id <= 0) {
            throw new InvalidItemException("ID pozitif olmalı: " + id);
        }
        this.id = id;
        this.name = requireText(name, "eşya adı");
        this.category = pick(category, CATEGORIES, "kategori");
        this.color = requireText(color, "renk");
        this.location = pick(location, LOCATIONS, "konum");
        this.description = description == null ? "" : description.trim();
        this.reportDate = reportDate == null ? LocalDate.now() : reportDate;
    }

    protected static String requireText(String value, String field) throws InvalidItemException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidItemException("Boş bırakılamaz: " + field);
        }
        return value.trim();
    }

    private static String pick(String value, String[] options, String field) throws InvalidItemException {
        String v = value == null ? "" : value.trim();
        for (String option : options) {
            if (option.equalsIgnoreCase(v)) {
                return option;
            }
        }
        throw new InvalidItemException("Geçersiz " + field + ": '" + v + "'");
    }

    public abstract void displayInfo();

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getColor() { return color; }
    public String getLocation() { return location; }
    public String getDescription() { return description; }
    public LocalDate getReportDate() { return reportDate; }
    public Status getStatus() { return status; }

    public void setName(String name) throws InvalidItemException {
        this.name = requireText(name, "eşya adı");
    }

    public void setCategory(String category) throws InvalidItemException {
        this.category = pick(category, CATEGORIES, "kategori");
    }

    public void setColor(String color) throws InvalidItemException {
        this.color = requireText(color, "renk");
    }

    public void setLocation(String location) throws InvalidItemException {
        this.location = pick(location, LOCATIONS, "konum");
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public void setStatus(Status status) {
        if (status != null) {
            this.status = status;
        }
    }
}
