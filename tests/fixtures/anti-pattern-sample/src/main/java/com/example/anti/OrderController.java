// Anti-pattern sample. DO NOT use as a template.
//
// Violations:
// - field injection with @Autowired
// - @RequestMapping with method= instead of @PostMapping
// - returns JPA entity (Order) from controller
// - findAll() without Pageable
// - returns List<Order> which forces lazy loading during Jackson serialization
// - get(Long id) has no @PathVariable - id will be null at runtime (bonus bug
//   showing why @PathVariable is mandatory when the route declares {id})
package com.example.anti;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService service;

    @RequestMapping(method = RequestMethod.GET)
    public List<Order> all() {
        return service.findAll();
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.GET)
    public Order get(Long id) {
        return service.findOne(id);
    }
}
