// Anti-pattern sample. DO NOT use as a template.
//
// Violations:
// - javax.persistence import (Boot 2 leftover, will not compile under Boot 3)
// - Lombok @Data on @Entity breaks equality during lazy loading
// - default eager fetch on @ManyToOne
package com.example.anti;

import javax.persistence.*;
import lombok.Data;

@Entity
@Data
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String sku;

    @ManyToOne
    private Customer customer;
}
