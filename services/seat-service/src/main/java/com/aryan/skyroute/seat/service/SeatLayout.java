package com.aryan.skyroute.seat.service;

import com.aryan.skyroute.common.enums.SeatType;
import com.aryan.skyroute.common.exception.BadRequestException;
import com.aryan.skyroute.seat.dto.SeatMapRequest;
import com.aryan.skyroute.seat.model.Seat;
import com.aryan.skyroute.seat.model.SeatMap;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Turns a layout such as 3-3 into single seats. */
final class SeatLayout {

    /** Airlines skip the letter I: it looks like the number 1. */
    private static final String LETTERS = "ABCDEFGHJK";

    private final List<SeatType> columns = new ArrayList<>();

    SeatLayout(String layout) {
        String[] blocks = layout.split("-");
        for (int b = 0; b < blocks.length; b++) {
            int size = Integer.parseInt(blocks[b]);
            for (int s = 0; s < size; s++) {
                boolean window = (b == 0 && s == 0) || (b == blocks.length - 1 && s == size - 1);
                boolean aisle = (b > 0 && s == 0) || (b < blocks.length - 1 && s == size - 1);
                // A single seat at the wall is both; travelers look for the window.
                columns.add(window ? SeatType.WINDOW : aisle ? SeatType.AISLE : SeatType.MIDDLE);
            }
        }
        if (columns.size() > LETTERS.length()) {
            throw new BadRequestException("A row can have at most " + LETTERS.length() + " seats");
        }
    }

    int seatsPerRow() {
        return columns.size();
    }

    List<Seat> generate(SeatMap map, SeatMapRequest request) {
        List<Seat> seats = new ArrayList<>();
        for (int row = map.getFirstRow(); row <= map.getLastRow(); row++) {
            boolean extraLegroom = request.extraLegroomRows().contains(row);
            for (int c = 0; c < columns.size(); c++) {
                Seat seat = new Seat();
                seat.setSeatMap(map);
                seat.setRowNumber(row);
                seat.setColumnLetter(LETTERS.substring(c, c + 1));
                seat.setSeatNumber(row + seat.getColumnLetter());
                seat.setType(columns.get(c));
                seat.setExtraLegroom(extraLegroom);
                BigDecimal surcharge = switch (columns.get(c)) {
                    case WINDOW -> request.windowSurcharge();
                    case AISLE -> request.aisleSurcharge();
                    case MIDDLE -> BigDecimal.ZERO;
                };
                seat.setSurcharge(extraLegroom ? surcharge.add(request.extraLegroomSurcharge()) : surcharge);
                seats.add(seat);
            }
        }
        return seats;
    }
}
