package com.diecastgarage.data

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Color
import com.diecastgarage.ui.theme.CardColor

/** Placeholder catalogue for the prototype build. Replaced by Supabase data in a later step. */
object SampleData {
    val cars: List<Car> = listOf(
        Car("c1", "HTB12", "Skyline GT\u2011R (BNR34)", 2024, "HW J-Imports", 3, 10, "Mainline", CardColor.Mainline, Color(0xFFE4002B), Silhouette.Coupe),
        Car("c2", "HKG81", "'71 Datsun 510 Wagon", 2024, "HW Wagons", 7, 10, "Mainline", CardColor.Mainline, Color(0xFF7FD1C8), Silhouette.Wagon),
        Car("c3", "HKJ19", "Custom Camaro", 2024, "Treasure Hunt", 5, 15, "Mainline", CardColor.Rare, Color(0xFFF2B705), Silhouette.Muscle, rare = "TH"),
        Car("c4", "HCV04", "Bone Shaker", 2023, "Premium", 2, 5, "Premium", CardColor.Premium, Color(0xFFC9C9C4), Silhouette.Rod),
        Car("c5", "HKK42", "Twin Mill", 2024, "HW Dream Garage", 5, 5, "Mainline", CardColor.Mainline, Color(0xFF1E4FD8), Silhouette.Wedge),
        Car("c6", "HKH77", "F\u2011150 Lightning", 2024, "HW Trucks", 4, 10, "Mainline", CardColor.Green, Color(0xFF2C7A35), Silhouette.Truck),
        Car("c7", "HCW22", "'68 Camaro", 2023, "HW Muscle Mania", 9, 10, "Mainline", CardColor.Yellow, Color(0xFFF2B705), Silhouette.Muscle),
        Car("c8", "HCJ88", "Skyline R33", 2023, "Premium", 3, 5, "Premium", CardColor.Premium, Color(0xFF1E4FD8), Silhouette.Coupe),
        Car("c9", "HKC05", "Rodger Dodger", 2024, "HW Rod Squad", 1, 10, "Mainline", CardColor.Silver, Color(0xFF6F757E), Silhouette.Rod),
        Car("c10", "GRX61", "Skyline GT\u2011R (BNR34)", 2022, "HW Turbo", 8, 10, "Mainline", CardColor.Mainline, Color(0xFF1E4FD8), Silhouette.Coupe),
        Car("c11", "HKJ55", "'67 Camaro", 2024, "Super Treasure Hunt", 3, 15, "Mainline", CardColor.Rare, Color(0xFFE4002B), Silhouette.Muscle, rare = "STH"),
        Car("c12", "HKK10", "Deora II", 2024, "HW Dream Garage", 3, 5, "Mainline", CardColor.Purple, Color(0xFFE4002B), Silhouette.Wedge),
    )

    fun byId(id: String) = cars.first { it.id == id }
}

/** In-memory garage and wishlist (lost when the app closes). Local database comes next. */
object GarageStore {
    val owned = mutableStateMapOf("c1" to 2, "c2" to 1, "c3" to 1, "c4" to 1, "c5" to 1, "c9" to 3)
    val wishlist = mutableStateListOf("c10", "c11", "c6")
    val recent = mutableStateListOf("c5", "c4", "c3", "c2", "c1", "c9")

    fun count(id: String) = owned[id] ?: 0

    fun setCount(id: String, n: Int) {
        if (n <= 0) { owned.remove(id); recent.remove(id) } else {
            if (id !in owned) { recent.remove(id); recent.add(0, id) }
            owned[id] = n
        }
    }

    fun toggleWish(id: String) { if (!wishlist.remove(id)) wishlist.add(id) }
    fun isWished(id: String) = id in wishlist
}
