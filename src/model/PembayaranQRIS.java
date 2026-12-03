
package model;

import java.util.UUID;

public class PembayaranQRIS implements MetodePembayaran {

    private String merchantId;
    private String statusValidasi = "BELUM_DIPROSES";

    public PembayaranQRIS(String merchantId) {
        this.merchantId = merchantId;
    }

    @Override
    public String prosesPembayaran(String idTrx, double tagihan) {

        if (merchantId == null || merchantId.trim().isEmpty()
                || idTrx == null || idTrx.trim().isEmpty()
                || tagihan <= 0) {
            statusValidasi = "GAGAL";
            throw new IllegalArgumentException(
                "Merchant ID, ID transaksi, atau tagihan tidak valid"
            );
        }

        // Simulasi proses pembayaran QRIS
        String referensi = "QRIS-" + UUID.randomUUID();

        statusValidasi = "BERHASIL";

        return referensi;
    }

    @Override
    public String getStatusValidasi() {
        return statusValidasi;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public void setStatusValidasi(String statusValidasi) {
        this.statusValidasi = statusValidasi;
    }
}
