package model;

public abstract class Pengguna {
    protected String idUser;
    protected String nama;
    protected String email;
    protected String password;

    public Pengguna(String idUser, String nama, String email, String password) {
        this.idUser = idUser;
        this.nama = nama;
        this.email = email;
        this.password = password;
    }

    public abstract String getRole();

    public abstract void tampilkanDashboard();

    public String getIdUser() {
        return idUser;
    }

    public String getNama() {
        return nama;
    }

    // Tambahan getter agar package service (KelolaAkun) bisa membaca email &
    // password saat simpan/login
    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }
}