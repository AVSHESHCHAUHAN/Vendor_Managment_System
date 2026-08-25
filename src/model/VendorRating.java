package model;

import exception.InvalidDataException;
import java.time.LocalDate;

public class VendorRating {

    private static int idCounter = 6000;

    private final int ratingId;
    private final int vendorId;
    private final int score; // 1 to 5
    private final String remark;
    private final LocalDate date;

    public VendorRating(int vendorId, int score, String remark) {
        if (score < 1 || score > 5) {
            throw new InvalidDataException("Rating score must be between 1 and 5");
        }
        this.ratingId = ++idCounter;
        this.vendorId = vendorId;
        this.score = score;
        this.remark = remark;
        this.date = LocalDate.now();
    }

    public int getRatingId() {
        return ratingId;
    }

    public int getVendorId() {
        return vendorId;
    }

    public int getScore() {
        return score;
    }

    public String getRemark() {
        return remark;
    }

    public LocalDate getDate() {
        return date;
    }

    @Override
    public String toString() {
        return "Rating#" + ratingId + " | Vendor#" + vendorId + " | " + score + "/5 | " + remark;
    }
}
