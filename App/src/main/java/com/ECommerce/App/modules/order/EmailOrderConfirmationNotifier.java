package com.ECommerce.App.modules.order;

import com.ECommerce.App.modules.payment.CustomerPayment;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailOrderConfirmationNotifier implements OrderConfirmationNotifier {

	private static final Logger LOGGER = LoggerFactory.getLogger(EmailOrderConfirmationNotifier.class);

	private final JavaMailSender mailSender;
	private final String fromAddress;

	public EmailOrderConfirmationNotifier(
			JavaMailSender mailSender,
			@Value("${app.mail.from:no-reply@shopsphere.local}") String fromAddress) {
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
	}

	@Override
	public void sendConfirmation(CustomerOrder order, CustomerPayment payment) {
		if (order.getUser() == null || order.getUser().getEmail() == null) {
			return;
		}
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(order.getUser().getEmail());
		message.setSubject("ShopSphere Order Confirmation #" + order.getId());
		message.setText(buildBody(order, payment));
		try {
			mailSender.send(message);
		} catch (MailException exception) {
			LOGGER.warn("Order confirmation email delivery failed for order #{}: {}",
					order.getId(), exception.getMessage());
		}
	}

	private String buildBody(CustomerOrder order, CustomerPayment payment) {
		StringBuilder body = new StringBuilder();
		body.append("Thank you for your order with ShopSphere!\n\n")
				.append("Order ID: #").append(order.getId()).append('\n')
				.append("Order Status: ").append(order.getStatus()).append('\n')
				.append("Fulfillment Status: ").append(order.getFulfillmentStatus()).append('\n');

		if (payment != null) {
			body.append("Razorpay Order ID: ").append(order.getRazorpayOrderId()).append('\n')
					.append("Payment ID: ").append(payment.getRazorpayPaymentId()).append('\n')
					.append("Payment Status: ").append(payment.getStatus()).append('\n')
					.append("Amount Paid: ").append(formatInr(payment.getAmountPaise())).append('\n')
					.append("Paid At: ").append(payment.getVerifiedAt()).append('\n');
		}

		body.append("\nItems:\n");
		for (CustomerOrderItem item : order.getItems()) {
			body.append("- ")
					.append(item.getQuantity())
					.append(" x ")
					.append(item.getProductName())
					.append(" @ INR ").append(item.getUnitPrice())
					.append(" = INR ").append(item.getLineTotal())
					.append('\n');
		}

		body.append("\nSubtotal: ").append(formatInr(order.getSubtotalPaise())).append('\n');
		if (order.getDiscountPaise() > 0) {
			body.append("Discount (")
					.append(order.getPromotionCode() == null ? "PROMO" : order.getPromotionCode())
					.append("): -").append(formatInr(order.getDiscountPaise())).append('\n');
		}
		body.append("Total: ").append(formatInr(order.getAmountPaise())).append('\n');

		if (order.getShippingFullName() != null) {
			body.append("\nShipping Address:\n")
					.append(order.getShippingFullName()).append('\n')
					.append(order.getShippingAddressLine1());
			if (order.getShippingAddressLine2() != null && !order.getShippingAddressLine2().isBlank()) {
				body.append(", ").append(order.getShippingAddressLine2());
			}
			body.append('\n')
					.append(order.getShippingCity()).append(", ")
					.append(order.getShippingState()).append(" - ")
					.append(order.getShippingPincode()).append('\n')
					.append("Phone: ").append(order.getShippingPhoneNumber()).append('\n');
		}

		return body.toString();
	}

	private String formatInr(long paise) {
		return "INR " + BigDecimal.valueOf(paise, 2).setScale(2, RoundingMode.UNNECESSARY);
	}
}
