package interfaces;

import java.util.List;

public interface Crud <T, ID>{
    boolean tambah(T data);
    List<T> lihatSemua();
    T cariById(ID id);
    boolean update(T data);
    boolean hapus(ID id);
} 
