package com.moneytrack.app.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIconMapper {
    val availableIcons: List<CategoryIconOption> = listOf(
        CategoryIconOption("restaurant", "Alimentación", Icons.Outlined.Restaurant),
        CategoryIconOption("local_cafe", "Café", Icons.Outlined.LocalCafe),
        CategoryIconOption("directions_car", "Transporte", Icons.Outlined.DirectionsCar),
        CategoryIconOption("home", "Vivienda", Icons.Outlined.Home),
        CategoryIconOption("movie", "Entretenimiento", Icons.Outlined.Movie),
        CategoryIconOption("medical_services", "Salud", Icons.Outlined.MedicalServices),
        CategoryIconOption("school", "Educación", Icons.Outlined.School),
        CategoryIconOption("shopping_bag", "Compras", Icons.Outlined.ShoppingBag),
        CategoryIconOption("bolt", "Servicios", Icons.Outlined.Bolt),
        CategoryIconOption("wifi", "Internet", Icons.Outlined.Wifi),
        CategoryIconOption("payments", "Salario", Icons.Outlined.Payments),
        CategoryIconOption("laptop_mac", "Freelance", Icons.Outlined.LaptopMac),
        CategoryIconOption("trending_up", "Inversiones", Icons.AutoMirrored.Outlined.TrendingUp),
        CategoryIconOption("storefront", "Negocios", Icons.Outlined.Storefront),
        CategoryIconOption("savings", "Ahorros", Icons.Outlined.Savings),
        CategoryIconOption("attach_money", "Dinero", Icons.Outlined.AttachMoney),
        CategoryIconOption("card_giftcard", "Regalos", Icons.Outlined.CardGiftcard),
        CategoryIconOption("fitness_center", "Deporte", Icons.Outlined.FitnessCenter),
        CategoryIconOption("flight", "Viajes", Icons.Outlined.Flight),
        CategoryIconOption("pets", "Mascotas", Icons.Outlined.Pets),
        CategoryIconOption("category", "Otros", Icons.Outlined.Category)
    )

    val availableColorHexes: List<Long> = listOf(
        0xFF0F766E,
        0xFF16A34A,
        0xFF059669,
        0xFF0284C7,
        0xFF2563EB,
        0xFF4F46E5,
        0xFF7C3AED,
        0xFFDB2777,
        0xFFDC2626,
        0xFFEA580C,
        0xFFD97706,
        0xFF475569
    )

    fun iconForKey(key: String): ImageVector {
        return availableIcons.firstOrNull { it.key == key }?.icon ?: Icons.Outlined.Category
    }
}
