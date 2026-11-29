package interfaces;

import model.FoundItem;
import model.LostItem;

public interface Matchable {

    // 0 ile 100 arasında benzerlik puanı döndürür
    int calculateScore(LostItem lost, FoundItem found);
}
