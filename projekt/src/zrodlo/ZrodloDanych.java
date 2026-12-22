package zrodlo;

import model.Lot;

import java.time.LocalTime;
import java.util.List;

public interface ZrodloDanych {
    List<Lot> pobierzLotyDoCzasu(LocalTime czas);

    default List<Lot> pobierzNoweLoty() {
        return pobierzLotyDoCzasu(LocalTime.MAX);
    }
}