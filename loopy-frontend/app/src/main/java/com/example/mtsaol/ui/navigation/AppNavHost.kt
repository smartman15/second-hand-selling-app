package com.example.mtsaol.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mtsaol.ui.screens.MainScreen
import com.example.mtsaol.ui.screens.WelcomeScreen
import com.example.mtsaol.ui.screens.activity.OrderDetailScreen
import com.example.mtsaol.ui.screens.auth.LoginScreen
import com.example.mtsaol.ui.screens.auth.RegisterScreen
import com.example.mtsaol.ui.screens.checkout.CheckoutReviewScreen
import com.example.mtsaol.ui.screens.checkout.CheckoutScreen
import com.example.mtsaol.ui.screens.detail.ItemDetailScreen
import com.example.mtsaol.ui.screens.payment.PaymentScreen
import com.example.mtsaol.ui.screens.payment.PaymentSuccessScreen
import com.example.mtsaol.ui.screens.payment.PaymentVAScreen
import com.example.mtsaol.ui.screens.post.PostItemScreen
import com.example.mtsaol.ui.screens.profile.RatingReviewScreen
import com.example.mtsaol.ui.screens.search.SearchScreen
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun AppNavHost(
    viewModel: MainViewModel = viewModel()
) {
    val navController = rememberNavController()
    val currentUser by viewModel.currentUser.collectAsState()

    NavHost(
        navController = navController,
        startDestination = Screen.Welcome.route
    ) {
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onStartNow = {
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = viewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = viewModel,
                onRegisterSuccessToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateBackToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Main.route) {
            LaunchedEffect(currentUser) {
                if (currentUser == null) {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            MainScreen(
                viewModel = viewModel,
                onOpenSearch = { navController.navigate(Screen.Search.route) },
                onOpenItemDetail = { itemId ->
                    navController.navigate(Screen.ItemDetail.createRoute(itemId))
                },
                onOpenPostItem = { editItemId ->
                    navController.navigate(Screen.PostItem.createRoute(editItemId))
                },
                onOpenOrderDetail = { orderId ->
                    navController.navigate(Screen.OrderDetail.createRoute(orderId))
                },
                onOpenPayment = { orderId ->
                    navController.navigate(Screen.Payment.createRoute(orderId))
                },
                onOpenReviews = { itemId ->
                    navController.navigate(Screen.RatingReview.createRoute(itemId))
                },
                onLoggedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Search.route) {
            SearchScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSubmitSearch = { query ->
                    viewModel.setExploreQuery(query)
                    navController.popBackStack()
                },
                onSelectItem = { itemId ->
                    navController.navigate(Screen.ItemDetail.createRoute(itemId))
                }
            )
        }

        composable(
            route = Screen.PostItem.route,
            arguments = listOf(
                navArgument("editItemId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val editItemId = backStackEntry.arguments?.getString("editItemId")
            PostItemScreen(
                editItemId = editItemId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() },
                onViewPublishedItem = { newItemId ->
                    navController.navigate(Screen.ItemDetail.createRoute(newItemId)) {
                        popUpTo(Screen.PostItem.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.ItemDetail.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            ItemDetailScreen(
                itemId = itemId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onRentNow = { id ->
                    navController.navigate(Screen.Checkout.createRoute(id))
                },
                onEditItem = { id ->
                    navController.navigate(Screen.PostItem.createRoute(id))
                },
                onOpenReviews = { id ->
                    navController.navigate(Screen.RatingReview.createRoute(id))
                }
            )
        }

        composable(
            route = Screen.Checkout.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            CheckoutScreen(
                itemId = itemId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onProceedToReview = { id ->
                    navController.navigate(Screen.CheckoutReview.createRoute(id))
                }
            )
        }

        composable(
            route = Screen.CheckoutReview.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            CheckoutReviewScreen(
                itemId = itemId,
                viewModel = viewModel,
                onBack = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onOrderSubmitted = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.OrderDetail.route,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
            OrderDetailScreen(
                orderId = orderId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onProceedToPayment = { id ->
                    navController.navigate(Screen.Payment.createRoute(id))
                },
                onOpenReview = { itemId ->
                    navController.navigate(Screen.RatingReview.createRoute(itemId))
                }
            )
        }

        composable(
            route = Screen.Payment.route,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
            PaymentScreen(
                orderId = orderId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onProceedToVA = { id, method ->
                    viewModel.selectPaymentMethod(id, method)
                    navController.navigate(Screen.PaymentVA.createRoute(id))
                }
            )
        }

        composable(
            route = Screen.PaymentVA.route,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
            val orders by viewModel.orders.collectAsState()
            val order = orders.find { it.id == orderId }
            PaymentVAScreen(
                orderId = orderId,
                paymentMethod = order?.paymentMethod.orEmpty(),
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onPaymentSuccess = { id ->
                    navController.navigate(Screen.PaymentSuccess.createRoute(id)) {
                        popUpTo(Screen.Main.route)
                    }
                }
            )
        }

        composable(
            route = Screen.PaymentSuccess.route,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
            PaymentSuccessScreen(
                orderId = orderId,
                viewModel = viewModel,
                onOpenOrderDetail = { id ->
                    navController.navigate(Screen.OrderDetail.createRoute(id)) {
                        popUpTo(Screen.Main.route)
                    }
                },
                onBackHome = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.RatingReview.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            RatingReviewScreen(
                itemId = itemId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}