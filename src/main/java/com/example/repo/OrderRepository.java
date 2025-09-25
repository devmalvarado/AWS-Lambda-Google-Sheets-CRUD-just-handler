package com.example.repo;

import com.example.model.Order;
import java.util.List;
import java.util.Optional;

public interface OrderRepository {
    Order create(Order o) throws Exception;
    Optional<Order> findById(String id) throws Exception;
    List<Order> listAll(int limit) throws Exception;
    boolean update(String id, Order o) throws Exception;
    boolean delete(String id) throws Exception;
}
