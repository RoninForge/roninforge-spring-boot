---
name: spring-boot-new-rest-endpoint
description: "Scaffold a new Spring Boot 3 REST endpoint: record DTOs with Jakarta validation, controller with verb-specific mappings, constructor injection, service layer with @Transactional, ProblemDetail for errors, MockMvc slice test."
---

# Scaffold Spring Boot 3 REST Endpoint

## When to Use

When creating a new REST endpoint (e.g. `POST /api/orders`) or rewriting a Boot 2 controller in the Boot 3 style.

## Instructions

1. Decide the resource name and operations (e.g. `Order`: GET list, GET by id, POST create).

2. Create the request DTO as a `record` with Jakarta validation:

   ```java
   public record OrderRequest(
       @NotBlank @Size(max = 64) String sku,
       @Positive int quantity
   ) {}
   ```

3. Create the response DTO as a `record`:

   ```java
   public record OrderResponse(long id, String sku, int quantity, Instant createdAt) {}
   ```

4. Create the controller with verb-specific mappings, constructor injection, and `@Valid` on the request body:

   ```java
   @RestController
   @RequestMapping("/api/orders")
   class OrderController {
       private final OrderService orders;

       OrderController(OrderService orders) { this.orders = orders; }

       @PostMapping
       @ResponseStatus(HttpStatus.CREATED)
       OrderResponse create(@Valid @RequestBody OrderRequest req) {
           return orders.create(req);
       }

       @GetMapping
       Page<OrderResponse> list(
               @PageableDefault(size = 25, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
           return orders.list(pageable);
       }

       @GetMapping("/{id}")
       OrderResponse get(@PathVariable long id) {
           return orders.get(id);
       }
   }
   ```

5. Create the service with constructor injection and `@Transactional` boundaries:

   ```java
   @Service
   class OrderService {
       private final OrderRepository repo;

       OrderService(OrderRepository repo) { this.repo = repo; }

       @Transactional
       public OrderResponse create(OrderRequest req) {
           // simplified - real entities usually require related objects (Customer etc).
           // Adapt the constructor to match your Order entity.
           var order = new Order(req.sku(), req.quantity());
           var saved = repo.save(order);
           return toResponse(saved);
       }

       @Transactional(readOnly = true)
       public Page<OrderResponse> list(Pageable pageable) {
           return repo.findAll(pageable).map(this::toResponse);
       }

       @Transactional(readOnly = true)
       public OrderResponse get(long id) {
           return repo.findById(id).map(this::toResponse)
               .orElseThrow(() -> new EntityNotFoundException("order " + id));
       }

       private OrderResponse toResponse(Order o) {
           return new OrderResponse(o.getId(), o.getSku(), o.getQuantity(), o.getCreatedAt());
       }
   }
   ```

6. If not already present, add a global error handler with `ProblemDetail`:

   ```java
   @RestControllerAdvice
   class ApiErrorHandler {
       @ExceptionHandler(EntityNotFoundException.class)
       ProblemDetail notFound(EntityNotFoundException e) {
           return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
       }
   }
   ```

   The default `ResponseEntityExceptionHandler` covers validation errors; just enable `spring.mvc.problemdetails.enabled=true`.

7. Add a `@WebMvcTest` slice test for the controller:

   ```java
   @WebMvcTest(OrderController.class)
   class OrderControllerTest {
       @Autowired MockMvc mvc;
       @Autowired ObjectMapper json;
       @MockitoBean OrderService service;

       @Test @WithMockUser
       void createsOrder() throws Exception {
           when(service.create(any())).thenReturn(new OrderResponse(1L, "SKU-1", 3, Instant.now()));
           mvc.perform(post("/api/orders")
                   .contentType(MediaType.APPLICATION_JSON)
                   .content(json.writeValueAsString(new OrderRequest("SKU-1", 3))))
              .andExpect(status().isCreated())
              .andExpect(jsonPath("$.id").value(1));
       }
   }
   ```

## Anti-patterns to avoid

- Never return `Order` (the entity) from the controller.
- Never `@Autowired` a field; constructor-inject.
- Never use `@RequestMapping(method = ...)`; use `@GetMapping` etc.
- Never `findAll()` without `Pageable` on a list endpoint.
- Never use `@MockBean` (deprecated); use `@MockitoBean`.
