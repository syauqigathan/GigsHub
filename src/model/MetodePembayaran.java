
package model;

public interface MetodePembayaran {

    String prosesPembayaran(String idTrx, double tagihan);

    String getStatusValidasi();
}
