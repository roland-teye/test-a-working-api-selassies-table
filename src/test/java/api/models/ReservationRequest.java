package api.models;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public record ReservationRequest(
        Integer tableId, String date, String time, Integer partySize, String guestName, String phone) {

    /** The standard request from the test plan, on the given date. */
    public static ReservationRequest on(LocalDate date) {
        return new ReservationRequest(3, date.toString(), "19:30", 3, "Yaa Boateng", "0209988776");
    }

    public Map<String, Object> replacing(Map<String, Object> changes) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("tableId", tableId);
        body.put("date", date);
        body.put("time", time);
        body.put("partySize", partySize);
        body.put("guestName", guestName);
        body.put("phone", phone);
        body.putAll(changes);
        return body;
    }

    public ReservationRequest withTableId(int newTableId) {
        return new ReservationRequest(newTableId, date, time, partySize, guestName, phone);
    }

    public ReservationRequest withTime(String newTime) {
        return new ReservationRequest(tableId, date, newTime, partySize, guestName, phone);
    }

    public ReservationRequest withPartySize(int newPartySize) {
        return new ReservationRequest(tableId, date, time, newPartySize, guestName, phone);
    }

    public ReservationRequest withGuestName(String newGuestName) {
        return new ReservationRequest(tableId, date, time, partySize, newGuestName, phone);
    }

    public ReservationRequest withPhone(String newPhone) {
        return new ReservationRequest(tableId, date, time, partySize, guestName, newPhone);
    }
}