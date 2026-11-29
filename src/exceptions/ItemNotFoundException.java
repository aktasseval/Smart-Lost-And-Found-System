package exceptions;

public class ItemNotFoundException extends Exception {

    public ItemNotFoundException(String message) {
        super(message);
    }

    public ItemNotFoundException(int id) {
        super(id + " numaralı kayıt bulunamadı.");
    }
}
