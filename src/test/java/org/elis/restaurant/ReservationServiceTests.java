package org.elis.restaurant;

import org.elis.restaurant.entity.*;
import org.elis.restaurant.repository.ReservationRepository;
import org.elis.restaurant.repository.RestaurantTableRepository;
import org.elis.restaurant.repository.UserRepository;
import org.elis.restaurant.service.NotificationService;
import org.elis.restaurant.service.ReservationService;
import org.elis.restaurant.service.TableService;
import org.elis.restaurant.service.UserService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@ContextConfiguration(classes = {
        ReservationService.class,
        ReservationRepository.class,
        Clock.class,
        TableService.class,
        RestaurantTableRepository.class,
        UserService.class,
        UserRepository.class,
        PasswordEncoder.class,
        NotificationService.class



})
public class ReservationServiceTests {


    @InjectMocks
    private ReservationService reservationService;
    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private TableService tableService;
    @Mock
    private RestaurantTableRepository restaurantTableRepository;
    @InjectMocks
    private UserService userService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UserRepository userRepository;
    @Mock
    private Clock clock;
    @Mock
    private NotificationService notificationService;

    @Test
    protected void createReservationValidRequestReturnsConfirmedReservationWithAssignedTable(){
        Mockito.when(passwordEncoder.encode(Mockito.anyString()))
                .thenReturn("encoded-password");
        Mockito.when(userRepository.save(Mockito.any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        User cliente=userService.registerCustomer("Pietro Alfonsetti","p.alfonsetti@bsl.it","IL0veMamma");
        RestaurantTable table = RestaurantTable.builder()
                .seats(3)
                .active(true)
                .tableNumber(4)
                .build();
        Mockito.when(tableService.findSmallestAvailableTable(LocalDate.now(), TimeSlot.LUNCH, 3))
                .thenReturn(Optional.of(table));
        Mockito.when(reservationRepository.save(Mockito.any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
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
