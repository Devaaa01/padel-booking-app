package com.example.booking_padel.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Padel court configuration and static catalog matching padel-ui/app.js.
 */
public class CourtInfo {
    public static final int OPEN_HOUR = 7;
    public static final int CLOSE_HOUR = 23;
    public static final int MAX_DAYS_AHEAD = 30;

    public static final String TYPE_OUTDOOR = "outdoor";
    public static final String TYPE_INDOOR = "indoor";
    public static final String TYPE_GLASS = "glass";

    private String type;
    private String label;
    private long pricePerHour;
    private int courtCount;

    private static final Map<String, CourtInfo> COURTS = new LinkedHashMap<>();
    private static final Map<String, ExtraOption> EXTRAS = new LinkedHashMap<>();
    private static final Map<String, PaymentOption> PAYMENTS = new LinkedHashMap<>();

    static {
        COURTS.put(TYPE_OUTDOOR, new CourtInfo(TYPE_OUTDOOR, "Outdoor Classic", 120000L, 3));
        COURTS.put(TYPE_INDOOR, new CourtInfo(TYPE_INDOOR, "Indoor Panoramic", 180000L, 2));
        COURTS.put(TYPE_GLASS, new CourtInfo(TYPE_GLASS, "Premium Glass", 240000L, 1));

        EXTRAS.put("racket", new ExtraOption("racket", "Racket rental", 30000L));
        EXTRAS.put("ball", new ExtraOption("ball", "New balls", 20000L));
        EXTRAS.put("towel", new ExtraOption("towel", "Towel", 10000L));

        PAYMENTS.put("google", new PaymentOption("google", "Google Pay"));
        PAYMENTS.put("apple", new PaymentOption("apple", "Apple Pay"));
        PAYMENTS.put("paypal", new PaymentOption("paypal", "PayPal"));
        PAYMENTS.put("visa", new PaymentOption("visa", "Credit Card"));
        PAYMENTS.put("qris", new PaymentOption("qris", "QRIS"));
    }

    public static class ExtraOption {
        private String key;
        private String label;
        private long price;

        public ExtraOption() {
        }

        public ExtraOption(String key, String label, long price) {
            this.key = key;
            this.label = label;
            this.price = price;
        }

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public long getPrice() {
            return price;
        }

        public void setPrice(long price) {
            this.price = price;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ExtraOption that = (ExtraOption) o;
            return price == that.price &&
                    Objects.equals(key, that.key) &&
                    Objects.equals(label, that.label);
        }

        @Override
        public int hashCode() {
            return Objects.hash(key, label, price);
        }
    }

    public static class PaymentOption {
        private String key;
        private String label;

        public PaymentOption() {
        }

        public PaymentOption(String key, String label) {
            this.key = key;
            this.label = label;
        }

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            PaymentOption that = (PaymentOption) o;
            return Objects.equals(key, that.key) &&
                    Objects.equals(label, that.label);
        }

        @Override
        public int hashCode() {
            return Objects.hash(key, label);
        }
    }

    public CourtInfo() {
    }

    public CourtInfo(String type, String label, long pricePerHour, int courtCount) {
        this.type = type;
        this.label = label;
        this.pricePerHour = pricePerHour;
        this.courtCount = courtCount;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public long getPricePerHour() {
        return pricePerHour;
    }

    public void setPricePerHour(long pricePerHour) {
        this.pricePerHour = pricePerHour;
    }

    public int getCourtCount() {
        return courtCount;
    }

    public void setCourtCount(int courtCount) {
        this.courtCount = courtCount;
    }

    public static CourtInfo getCourt(String type) {
        if (type == null) return null;
        return COURTS.get(type);
    }

    public static long getExtraPrice(String key) {
        if (key == null) return 0L;
        ExtraOption option = EXTRAS.get(key);
        return option != null ? option.getPrice() : 0L;
    }

    public static String getExtraLabel(String key) {
        if (key == null) return "";
        ExtraOption option = EXTRAS.get(key);
        return option != null ? option.getLabel() : key;
    }

    public static String getPaymentLabel(String key) {
        if (key == null) return "";
        PaymentOption option = PAYMENTS.get(key);
        return option != null ? option.getLabel() : key;
    }

    public static List<CourtInfo> getOrderedCourts() {
        return Collections.unmodifiableList(new ArrayList<>(COURTS.values()));
    }

    public static List<ExtraOption> getOrderedExtras() {
        return Collections.unmodifiableList(new ArrayList<>(EXTRAS.values()));
    }

    public static List<PaymentOption> getOrderedPayments() {
        return Collections.unmodifiableList(new ArrayList<>(PAYMENTS.values()));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CourtInfo courtInfo = (CourtInfo) o;
        return pricePerHour == courtInfo.pricePerHour &&
                courtCount == courtInfo.courtCount &&
                Objects.equals(type, courtInfo.type) &&
                Objects.equals(label, courtInfo.label);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, label, pricePerHour, courtCount);
    }

    @Override
    public String toString() {
        return "CourtInfo{" +
                "type='" + type + '\'' +
                ", label='" + label + '\'' +
                ", pricePerHour=" + pricePerHour +
                ", courtCount=" + courtCount +
                '}';
    }
}
