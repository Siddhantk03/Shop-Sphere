package com.ECommerce.App.modules.order;

import com.ECommerce.App.modules.address.Address;
import com.ECommerce.App.modules.address.AddressType;
import com.ECommerce.App.modules.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
		name = "customer_orders",
		uniqueConstraints = @UniqueConstraint(name = "uk_customer_order_razorpay_id", columnNames = "razorpay_order_id"))
public class CustomerOrder {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "razorpay_order_id", nullable = false, length = 64)
	private String razorpayOrderId;

	@Column(nullable = false)
	private long amountPaise;

	@Column(nullable = false)
	private long subtotalPaise;

	@Column(nullable = false)
	private long discountPaise;

	@Column(name = "promotion_id")
	private Long promotionId;

	@Column(length = 32)
	private String promotionCode;

	@Column(nullable = false, length = 3)
	private String currency;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private OrderStatus status;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16, columnDefinition = "varchar(16) default 'UNFULFILLED'")
	private FulfillmentStatus fulfillmentStatus = FulfillmentStatus.UNFULFILLED;

	@Column(name = "fulfillment_updated_at")
	private Instant fulfillmentUpdatedAt;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@OneToMany(mappedBy = "customerOrder", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<CustomerOrderItem> items = new ArrayList<>();

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "address_id")
	private Address shippingAddress;

	@Column(length = 100)
	private String shippingFullName;

	@Column(length = 15)
	private String shippingPhoneNumber;

	@Column(length = 10)
	private String shippingPincode;

	@Column(length = 200)
	private String shippingAddressLine1;

	@Column(length = 200)
	private String shippingAddressLine2;

	@Column(length = 100)
	private String shippingCity;

	@Column(length = 100)
	private String shippingState;

	@Enumerated(EnumType.STRING)
	@Column(length = 16)
	private AddressType shippingAddressType;

	private Instant confirmationNotifiedAt;

	protected CustomerOrder() {
	}

	public CustomerOrder(User user, String razorpayOrderId, long amountPaise, String currency) {
		this(user, razorpayOrderId, amountPaise, currency, amountPaise, 0, null, null);
	}

	public CustomerOrder(
			User user,
			String razorpayOrderId,
			long amountPaise,
			String currency,
			long subtotalPaise,
			long discountPaise,
			Long promotionId,
			String promotionCode) {
		this.user = user;
		this.razorpayOrderId = razorpayOrderId;
		this.amountPaise = amountPaise;
		this.subtotalPaise = subtotalPaise;
		this.discountPaise = discountPaise;
		this.promotionId = promotionId;
		this.promotionCode = promotionCode;
		this.currency = currency;
		this.status = OrderStatus.PENDING;
	}

	@PrePersist
	void setCreatedAt() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public Long getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getRazorpayOrderId() {
		return razorpayOrderId;
	}

	public long getAmountPaise() {
		return amountPaise;
	}

	public long getSubtotalPaise() {
		return subtotalPaise;
	}

	public long getDiscountPaise() {
		return discountPaise;
	}

	public Long getPromotionId() {
		return promotionId;
	}

	public String getPromotionCode() {
		return promotionCode;
	}

	public String getCurrency() {
		return currency;
	}

	public OrderStatus getStatus() {
		return status;
	}

	public FulfillmentStatus getFulfillmentStatus() {
		return fulfillmentStatus;
	}

	public Instant getFulfillmentUpdatedAt() {
		return fulfillmentUpdatedAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public List<CustomerOrderItem> getItems() {
		return items;
	}

	public Address getShippingAddress() {
		return shippingAddress;
	}

	public String getShippingFullName() {
		return shippingFullName;
	}

	public String getShippingPhoneNumber() {
		return shippingPhoneNumber;
	}

	public String getShippingPincode() {
		return shippingPincode;
	}

	public String getShippingAddressLine1() {
		return shippingAddressLine1;
	}

	public String getShippingAddressLine2() {
		return shippingAddressLine2;
	}

	public String getShippingCity() {
		return shippingCity;
	}

	public String getShippingState() {
		return shippingState;
	}

	public AddressType getShippingAddressType() {
		return shippingAddressType;
	}

	public Instant getConfirmationNotifiedAt() {
		return confirmationNotifiedAt;
	}

	public boolean isConfirmationNotified() {
		return confirmationNotifiedAt != null;
	}

	public void markConfirmationNotified() {
		if (this.confirmationNotifiedAt == null) {
			this.confirmationNotifiedAt = Instant.now();
		}
	}

	public void assignShippingAddress(Address address) {
		this.shippingAddress = address;
		if (address != null) {
			this.shippingFullName = address.getFullName();
			this.shippingPhoneNumber = address.getPhoneNumber();
			this.shippingPincode = address.getPincode();
			this.shippingAddressLine1 = address.getAddressLine1();
			this.shippingAddressLine2 = address.getAddressLine2();
			this.shippingCity = address.getCity();
			this.shippingState = address.getState();
			this.shippingAddressType = address.getAddressType();
		}
	}

	public void addItem(CustomerOrderItem item) {
		items.add(item);
	}

	public void markPaid() {
		status = OrderStatus.PAID;
	}

	public void markCancelled() {
		status = OrderStatus.CANCELLED;
	}

	public void markFailed() {
		status = OrderStatus.FAILED;
	}

	public void updateFulfillmentStatus(FulfillmentStatus nextStatus) {
		if (status != OrderStatus.PAID) {
			throw new com.ECommerce.App.common.exception.ResourceConflictException(
					"Only paid orders can be fulfilled.");
		}
		if (nextStatus == fulfillmentStatus) return;
		FulfillmentStatus expected = switch (fulfillmentStatus) {
			case UNFULFILLED -> FulfillmentStatus.PROCESSING;
			case PROCESSING -> FulfillmentStatus.SHIPPED;
			case SHIPPED -> FulfillmentStatus.DELIVERED;
			case DELIVERED -> null;
		};
		if (nextStatus != expected) {
			throw new com.ECommerce.App.common.exception.ResourceConflictException(
					"Order fulfillment must advance one step at a time.");
		}
		fulfillmentStatus = nextStatus;
		fulfillmentUpdatedAt = Instant.now();
	}
}
