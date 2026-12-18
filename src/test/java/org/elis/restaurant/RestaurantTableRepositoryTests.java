package org.elis.restaurant;


import org.apache.catalina.LifecycleState;
import org.elis.restaurant.entity.RestaurantTable;
import org.elis.restaurant.repository.RestaurantTableRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;


@DataJpaTest(properties = "spring.sql.init.mode=never")
public class RestaurantTableRepositoryTests {

    @Autowired
    private RestaurantTableRepository repo;

    @Test
    protected void findByTableNumberWhenExistsReturnsTable(){
        RestaurantTable r= RestaurantTable.builder().tableNumber(3).seats(4).build();
        repo.save(r);
        Assertions.assertEquals(Optional.of(r), repo.findByTableNumber(3));
    }


    @Test
    protected void findByTableNumberWhenMissingReturnsEmpty(){
        boolean result= repo.existsByTableNumber(99);
        assertFalse(result);

    }

    @Test
    protected void findByTableNumberWhenMissingReturnsEmptyVers2(){
        Assertions.assertEquals(Optional.empty(), repo.findByTableNumber(99));
    }

    @Test
    protected void existsByTableNumberReturnsTrueOnlyForExistingNumber(){
        RestaurantTable r= RestaurantTable.builder().tableNumber(1).seats(8).build();
        repo.save(r);
        r= RestaurantTable.builder().tableNumber(2).seats(8).build();
        repo.save(r);
        Assertions.assertAll(
                () -> Assertions.assertFalse(repo.findByTableNumber(1).isEmpty()),
                () -> Assertions.assertTrue(repo.findByTableNumber(2).isPresent())
        );
    }

    @Test
    protected void findByActiveTrueOrderByTableNumberAscExcludesInactiveTables(){
        RestaurantTable r= RestaurantTable.builder().tableNumber(1).seats(8).build();
        repo.save(r);
        r= RestaurantTable.builder().tableNumber(2).seats(8).build();
        repo.save(r);
        r= RestaurantTable.builder().tableNumber(3).seats(8).build();
        repo.save(r);
        List<RestaurantTable> lista= repo.findByActiveTrueOrderByTableNumberAsc();
        Assertions.assertAll(
                ()->Assertions.assertEquals(2, lista.size()),
                ()->Assertions.assertEquals(1, lista.getFirst().getTableNumber()),
                ()->Assertions.assertEquals(2, lista.get(1).getTableNumber())
        );
    }
}
