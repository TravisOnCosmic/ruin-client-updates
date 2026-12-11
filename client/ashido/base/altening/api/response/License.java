package client.ashido.base.altening.api.response;

import com.google.gson.annotations.SerializedName;

public class License {

    private String username;
    @SerializedName("hasLicense")
    private boolean premium;

    @SerializedName("licenseType")
    private String premiumName;

    @SerializedName("expires")
    private String expiryDate;

    public String getUsername() {
        return username;
    }

    public boolean isPremium() {
        return premium;
    }

    public String getPremiumName() {
        return premiumName;
    }

    public String getExpiryDate() {
        return expiryDate;
    }

    @Override
    public String toString() {
        return String.format("License[%s:%s:%s:%s]", username, premium, premiumName, expiryDate);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof License)) {
            return false;
        }

        License other = (License) obj;
        return other.getExpiryDate().equals(getExpiryDate()) && other.getPremiumName().equals(getPremiumName()) && other.isPremium() == isPremium() && other.getUsername().equals(getUsername());
    }
}