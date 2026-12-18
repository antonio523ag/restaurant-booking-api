package org.elis.restaurant.service.standard;

import org.elis.restaurant.RestaurantBookingApplication;
import org.elis.restaurant.entity.RestaurantTable;
import org.elis.restaurant.entity.TimeSlot;
import org.elis.restaurant.entity.User;
import org.elis.restaurant.service.ReservationService;
import org.elis.restaurant.service.TableService;
import org.elis.restaurant.service.UserService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;

import java.time.LocalDate;

@ContextConfiguration(classes = RestaurantBookingApplication.class)
@SpringBootTest
public class ReservationServiceTests2 {


    @Autowired
    private ReservationService reservationService;
    @Autowired
    private UserService userService;
    @Autowired
    private TableService tableService;

    @Test
    protected void createReservationValidRequestReturnsConfirmedReservationWithAssignedTable(){
        User cliente=userService.registerCustomer("Pietro Alfonsetti","p.alfonsetti@bsl.it","IL0veMamma");
        RestaurantTable table = RestaurantTable.builder()
                .seats(3)
                .active(true)
                .tableNumber(10)
                .build();
        tableService.create(table);
        Assertions.assertAll(
                ()->Assertions.assertNotNull(tableService.findSmallestAvailableTable(LocalDate.now(), TimeSlot.LUNCH,3)),
                ()->Assertions.assertNotNull(reservationService.createReservation(
                                cliente,
                                cliente.getFullName(),
                                cliente.getEmail(),
                                LocalDate.now(),
                                TimeSlot.LUNCH,
                                3))

        );
    }
}
