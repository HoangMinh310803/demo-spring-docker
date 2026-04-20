package com.example.demo_phase1.service;

import com.example.demo_phase1.dto.CreateOrderRequest;
import com.example.demo_phase1.dto.OrderDto;
import com.example.demo_phase1.dto.OrderDetailDto;
import com.example.demo_phase1.entity.Order;
import com.example.demo_phase1.entity.OrderDetail;
import com.example.demo_phase1.entity.Product;
import com.example.demo_phase1.entity.User;
import com.example.demo_phase1.exception.ResourceNotFoundException;
import com.example.demo_phase1.repository.OrderDetailRepository;
import com.example.demo_phase1.repository.OrderRepository;
import com.example.demo_phase1.repository.ProductRepository;
import com.example.demo_phase1.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository, OrderDetailRepository orderDetailRepository,
                        ProductRepository productRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    /**
     * Tạo một đơn hàng mới cho người dùng đang được xác thực.
     */
    @Transactional
    public OrderDto createOrder(CreateOrderRequest request) {
        // Lấy thông tin người dùng đang đăng nhập từ SecurityContext.
        User user = getCurrentUser();

        // Tạo một đối tượng Order mới và lưu vào DB để lấy ID
        // Tổng tiền sẽ được cập nhật sau
        Order order = new Order();
        order.setUser(user);
        order.setOrderDate(LocalDateTime.now());
        order.setTotalPrice(0.0);
        Order savedOrder = orderRepository.save(order);

        double totalPrice = 0;

        // Duyệt qua từng sản phẩm trong yêu cầu đặt hàng.
        for (CreateOrderRequest.OrderItemRequest itemRequest : request.getOrderItems()) {
            // Tìm sản phẩm trong DB. Nếu không thấy, ném lỗi.
            Product product = productRepository.findById(itemRequest.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + itemRequest.getProductId()));

            // Kiểm tra tồn kho. Nếu không đủ, ném lỗi
            if (product.getStock() < itemRequest.getQuantity()) {
                throw new IllegalArgumentException("Not enough stock for product: " + product.getName());
            }

            // Tạo một đối tượng OrderDetail và lưu vào DB
            OrderDetail orderDetail = new OrderDetail();
            orderDetail.setOrder(savedOrder);
            orderDetail.setProduct(product);
            orderDetail.setQuantity(itemRequest.getQuantity());
            orderDetail.setPrice(product.getPrice()); // Lưu lại giá tại thời điểm mua
            orderDetailRepository.save(orderDetail);

            // Cập nhật số lượng tồn kho của sản phẩm.
            product.setStock(product.getStock() - itemRequest.getQuantity());
            productRepository.save(product);

            // Cộng dồn vào tổng tiền của đơn hàng.
            totalPrice += product.getPrice() * itemRequest.getQuantity();
        }

        // Cập nhật lại tổng tiền cuối cùng cho đơn hàng và lưu lại.
        savedOrder.setTotalPrice(totalPrice);
        orderRepository.save(savedOrder);

        // Chuyển đổi Order entity thành OrderDto để trả về cho client.
        return convertToDto(savedOrder);
    }

    /**
     * Lấy danh sách tất cả các đơn hàng của người dùng đang đăng nhập.
     * @return Một danh sách các OrderDto.
     */
    public List<OrderDto> getMyOrders() {
        User user = getCurrentUser();
        return orderRepository.findByUser(user).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * Lấy thông tin chi tiết của một đơn hàng cụ thể bằng ID
     */
    public OrderDto getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
        return convertToDto(order);
    }

    /**
     * Hàm nội bộ để lấy thông tin User entity của người dùng đang đăng nhập.
     * Nó đọc thông tin username từ SecurityContextHolder, sau đó dùng UserRepository để
     * truy vấn thông tin đầy đủ từ database.
     * @return Entity User tương ứng.
     * @throws ResourceNotFoundException nếu không tìm thấy user trong database.
     */
    private User getCurrentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String username;
        if (principal instanceof UserDetails) {
            username = ((UserDetails) principal).getUsername();
        } else {
            username = principal.toString();
        }
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
    }

    /**
     * Hàm nội bộ để chuyển đổi một đối tượng Order (Entity) sang OrderDto (Data Transfer Object).
     * Việc này giúp tách biệt cấu trúc dữ liệu của database với cấu trúc dữ liệu trả về cho client,
     * đảm bảo tính bảo mật và linh hoạt.
     * @param order Đối tượng Order entity cần chuyển đổi.
     * @return Một đối tượng OrderDto.
     */
    private OrderDto convertToDto(Order order) {
        List<OrderDetailDto> detailDtos = order.getOrderDetails().stream()
                .map(detail -> new OrderDetailDto(
                        detail.getProduct().getId(),
                        detail.getProduct().getName(),
                        detail.getQuantity(),
                        detail.getPrice()))
                .collect(Collectors.toList());

        return new OrderDto(
                order.getId(),
                order.getUser().getUsername(),
                order.getOrderDate(),
                order.getTotalPrice(),
                detailDtos
        );
    }
}
