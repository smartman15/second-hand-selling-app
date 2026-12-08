package com.example.mtsaol.ui.navigation

sealed class Screen(val route: String) {
    data object Welcome : Screen("welcome")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Main : Screen("main")
    data object Search : Screen("search")
    data object PostItem : Screen("post_item?editItemId={editItemId}") {
        fun createRoute(editItemId: String? = null): String {
            return if (editItemId.isNullOrBlank()) "post_item" else "post_item?editItemId=$editItemId"
        }
    }
    data object ItemDetail : Screen("item_detail/{itemId}") {
        fun createRoute(itemId: String) = "item_detail/$itemId"
    }
    data object Checkout : Screen("checkout/{itemId}") {
        fun createRoute(itemId: String) = "checkout/$itemId"
    }
    data object CheckoutReview : Screen("checkout_review/{itemId}") {
        fun createRoute(itemId: String) = "checkout_review/$itemId"
    }
    data object OrderDetail : Screen("order_detail/{orderId}") {
        fun createRoute(orderId: String) = "order_detail/$orderId"
    }
    data object Payment : Screen("payment/{orderId}") {
        fun createRoute(orderId: String) = "payment/$orderId"
    }
    data object PaymentVA : Screen("payment_va/{orderId}") {
        fun createRoute(orderId: String) = "payment_va/$orderId"
    }
    data object PaymentSuccess : Screen("payment_success/{orderId}") {
        fun createRoute(orderId: String) = "payment_success/$orderId"
    }
    data object PurchaseCheckout : Screen("purchase_checkout/{itemId}") {
        fun createRoute(itemId: String) = "purchase_checkout/$itemId"
    }
    data object PaymentProof : Screen("payment_proof?orderId={orderId}&rentalId={rentalId}&amount={amount}") {
        fun createRoute(orderId: String? = null, rentalId: String? = null, amount: Double): String {
            return "payment_proof?orderId=${orderId.orEmpty()}&rentalId=${rentalId.orEmpty()}&amount=$amount"
        }
    }
    data object TransactionDetail : Screen("transaction_detail/{txType}/{txId}") {
        fun createRoute(txType: String, txId: String) = "transaction_detail/$txType/$txId"
    }
    data object RatingReview : Screen("rating_review/{itemId}") {
        fun createRoute(itemId: String) = "rating_review/$itemId"
    }
}

enum class BottomTab(val label: String) {
    HOME("Home"),
    EXPLORE("Explore"),
    MY_LISTINGS("My Listings"),
    POST("Post"),
    ACTIVITY("Activity"),
    PROFILE("Profile")
}