package com.ECommerce.App.modules.order;

import com.ECommerce.App.modules.payment.CustomerPayment;

public interface OrderConfirmationNotifier {

	void sendConfirmation(CustomerOrder order, CustomerPayment payment);
}
