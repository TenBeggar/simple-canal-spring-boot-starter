package tenbeggar.github.io.canal.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tenbeggar.github.io.canal.entity.Order;
import tenbeggar.github.io.canal.handler.SimpleCanalMessageHandler;

@Service
public class OrderCanalMessageHandler implements SimpleCanalMessageHandler<Order> {

    private final Logger log = LoggerFactory.getLogger(OrderCanalMessageHandler.class);

    @Override
    public void insert(Order order) {
        log.info("OrderCanalMessageHandler: insert order = {}", order);
    }

    @Override
    public void update(Order beforeOrder, Order afterOrder) {
        log.info("OrderCanalMessageHandler: update beforeOrder = {}", beforeOrder);
        log.info("OrderCanalMessageHandler: update afterOrder  = {}", afterOrder);
    }

    @Override
    public void delete(Order order) {
        log.info("OrderCanalMessageHandler: delete order = {}", order);
    }
}
