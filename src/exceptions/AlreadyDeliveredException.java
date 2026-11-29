package exceptions;

public class AlreadyDeliveredException extends Exception {

    public AlreadyDeliveredException(int id) {
        super(id + " numaralı eşya daha önce teslim edilmiş.");
    }
}
