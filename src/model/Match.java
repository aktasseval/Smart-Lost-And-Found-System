package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Match {

    public enum Status {
        ACTIVE("Aktif"),
        DELIVERED("Teslim edildi"),
        CLOSED("Kapandı");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final int lostId;
    private final int foundId;
    private final LocalDate createdAt;
    private Status status;
    private final Detail detail;

    public Match(int lostId, int foundId, int categoryPts, int colorPts, int locationPts, int namePts) {
        this(lostId, foundId, categoryPts, colorPts, locationPts, namePts, LocalDate.now(), Status.ACTIVE);
    }

    public Match(int lostId, int foundId, int categoryPts, int colorPts, int locationPts, int namePts,
                 LocalDate createdAt, Status status) {
        this.lostId = lostId;
        this.foundId = foundId;
        this.createdAt = createdAt;
        this.status = status;
        this.detail = new Detail(categoryPts, colorPts, locationPts, namePts);
    }

    // puanın hangi özelliklerden geldiğini tutan iç sınıf
    public class Detail {
        private final int categoryPts;
        private final int colorPts;
        private final int locationPts;
        private final int namePts;

        Detail(int categoryPts, int colorPts, int locationPts, int namePts) {
            this.categoryPts = categoryPts;
            this.colorPts = colorPts;
            this.locationPts = locationPts;
            this.namePts = namePts;
        }

        public int getCategoryPts() { return categoryPts; }
        public int getColorPts() { return colorPts; }
        public int getLocationPts() { return locationPts; }
        public int getNamePts() { return namePts; }

        public int getScore() {
            return Math.min(100, categoryPts + colorPts + locationPts + namePts);
        }

        public String getExplanation() {
            List<String> parts = new ArrayList<>();
            if (categoryPts > 0) parts.add("Kategori +" + categoryPts);
            if (colorPts > 0) parts.add("Renk +" + colorPts);
            if (locationPts > 0) parts.add("Konum +" + locationPts);
            if (namePts > 0) parts.add("İsim +" + namePts);
            return parts.isEmpty() ? "Eşleşen özellik yok" : String.join(" · ", parts);
        }
    }

    public String getKey() {
        return lostId + "-" + foundId;
    }

    public int getLostId() { return lostId; }
    public int getFoundId() { return foundId; }
    public LocalDate getCreatedAt() { return createdAt; }
    public Status getStatus() { return status; }
    public Detail getDetail() { return detail; }
    public int getScore() { return detail.getScore(); }

    public void setStatus(Status status) {
        this.status = status;
    }
}
