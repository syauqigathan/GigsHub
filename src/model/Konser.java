package model;

import java.time.LocalDate;

public class Konser {
    private String idKonser;
    private String namaKonser;
    private String artis;
    private LocalDate tanggalKonser;
    private String kota;
    private String alamatVenue;
    private double latitude;
    private double longitude;

    public Konser(String idKonser, String namaKonser, String artis, LocalDate tanggalKonser, String kota,
            String alamatVenue, double latitude, double longitude) {
        this.idKonser = idKonser;
        this.namaKonser = namaKonser;
        this.artis = artis;
        this.tanggalKonser = tanggalKonser;
        this.kota = kota;
        this.alamatVenue = alamatVenue;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public double hitungJarakDari(double latUser, double lonUser) {
        final double R = 6371.0; 

        double dLat = Math.toRadians(this.latitude - latUser);
        double dLon = Math.toRadians(this.longitude - lonUser);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(latUser)) * Math.cos(Math.toRadians(this.latitude))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    public String getIdKonser() {
        return idKonser;
    }

    public String getNamaKonser() {
        return namaKonser;
    }

    public String getKota() {
        return kota;
    }

    public String getArtis() {
        return artis;
    }

    public LocalDate getTanggalKonser() {
        return tanggalKonser;
    }

    public String getAlamatVenue() {
        return alamatVenue;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

}
