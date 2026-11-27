package com.example.travelloop.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SavedShoppingListItem(
    @SerialName("id") val id: String? = null,
    @SerialName("list_id") val listId: String? = null,
    @SerialName("name") val name: String,
    @SerialName("quantity") val quantity: String = "1",
    @SerialName("unit") val unit: String = "pcs",
    @SerialName("category") val category: String = "Groceries",
    @SerialName("brand") val brand: String? = null,
    @SerialName("estimated_price") val estimatedPrice: Double? = null,
    @SerialName("instructions") val instructions: String? = null,
    @SerialName("substitution_preference") val substitutionPreference: String? = "Ask before substituting"
)

@Serializable
data class SavedShoppingList(
    @SerialName("id") val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val items: List<SavedShoppingListItem> = emptyList()
)
