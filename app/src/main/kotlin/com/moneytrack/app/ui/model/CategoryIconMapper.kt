package com.moneytrack.app.ui.model

import androidx.annotation.StringRes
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
import com.moneytrack.app.R

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
    @param:StringRes val labelRes: Int
)

data class CategoryColorOption(
    val hex: Long,
    @param:StringRes val labelRes: Int
)

object CategoryIconMapper {
    val availableIcons: List<CategoryIconOption> = listOf(
        CategoryIconOption("restaurant", "Alimentación", Icons.Outlined.Restaurant, R.string.icon_restaurant),
        CategoryIconOption("local_cafe", "Café", Icons.Outlined.LocalCafe, R.string.icon_coffee),
        CategoryIconOption("directions_car", "Transporte", Icons.Outlined.DirectionsCar, R.string.icon_transport),
        CategoryIconOption("home", "Vivienda", Icons.Outlined.Home, R.string.icon_home),
        CategoryIconOption("movie", "Entretenimiento", Icons.Outlined.Movie, R.string.icon_entertainment),
        CategoryIconOption("medical_services", "Salud", Icons.Outlined.MedicalServices, R.string.icon_health),
        CategoryIconOption("school", "Educación", Icons.Outlined.School, R.string.icon_education),
        CategoryIconOption("shopping_bag", "Compras", Icons.Outlined.ShoppingBag, R.string.icon_shopping),
        CategoryIconOption("bolt", "Servicios", Icons.Outlined.Bolt, R.string.icon_utilities),
        CategoryIconOption("wifi", "Internet", Icons.Outlined.Wifi, R.string.icon_internet),
        CategoryIconOption("payments", "Salario", Icons.Outlined.Payments, R.string.icon_salary),
        CategoryIconOption("laptop_mac", "Freelance", Icons.Outlined.LaptopMac, R.string.icon_freelance),
        CategoryIconOption("trending_up", "Inversiones", Icons.AutoMirrored.Outlined.TrendingUp, R.string.icon_investments),
        CategoryIconOption("storefront", "Negocios", Icons.Outlined.Storefront, R.string.icon_business),
        CategoryIconOption("savings", "Ahorros", Icons.Outlined.Savings, R.string.icon_savings),
        CategoryIconOption("attach_money", "Dinero", Icons.Outlined.AttachMoney, R.string.icon_money),
        CategoryIconOption("card_giftcard", "Regalos", Icons.Outlined.CardGiftcard, R.string.icon_gifts),
        CategoryIconOption("fitness_center", "Deporte", Icons.Outlined.FitnessCenter, R.string.icon_fitness),
        CategoryIconOption("flight", "Viajes", Icons.Outlined.Flight, R.string.icon_travel),
        CategoryIconOption("pets", "Mascotas", Icons.Outlined.Pets, R.string.icon_pets),
        CategoryIconOption("category", "Otros", Icons.Outlined.Category, R.string.icon_other)
    )

    val availableColorOptions: List<CategoryColorOption> = listOf(
        CategoryColorOption(0xFF0F766E, R.string.color_teal),
        CategoryColorOption(0xFF16A34A, R.string.color_green),
        CategoryColorOption(0xFF059669, R.string.color_emerald),
        CategoryColorOption(0xFF0284C7, R.string.color_sky),
        CategoryColorOption(0xFF2563EB, R.string.color_blue),
        CategoryColorOption(0xFF4F46E5, R.string.color_indigo),
        CategoryColorOption(0xFF7C3AED, R.string.color_purple),
        CategoryColorOption(0xFFDB2777, R.string.color_pink),
        CategoryColorOption(0xFFDC2626, R.string.color_red),
        CategoryColorOption(0xFFEA580C, R.string.color_orange),
        CategoryColorOption(0xFFD97706, R.string.color_amber),
        CategoryColorOption(0xFF475569, R.string.color_slate)
    )

    val availableColorHexes: List<Long> = availableColorOptions.map { it.hex }

    private val iconsByKey: Map<String, ImageVector> = availableIcons.associate { it.key to it.icon }

    fun iconForKey(key: String): ImageVector {
        return iconsByKey[key] ?: Icons.Outlined.Category
    }
}
