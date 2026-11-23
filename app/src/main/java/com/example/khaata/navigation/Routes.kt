package com.example.khaata.navigation

object Routes {
    const val Login = "login"
    const val SignUp = "signup"

    // Tabs
    const val Hub = "hub"
    const val Squad = "squad"
    const val Settings = "settings"
    const val Admin = "admin"

    const val ArgFriendId = "friendId"
    const val ArgBillId = "billId"

    const val Friend = "friend/{$ArgFriendId}"
    const val Bill = "bill?$ArgBillId={$ArgBillId}&$ArgFriendId={$ArgFriendId}"

    fun friend(id: String) = "friend/$id"

    /** New bill (both null), edit an existing bill ([billId]) or start a bill with a friend ([friendId]). */
    fun bill(billId: String? = null, friendId: String? = null): String =
        "bill?" + listOfNotNull(
            billId?.let { "$ArgBillId=$it" },
            friendId?.let { "$ArgFriendId=$it" },
        ).joinToString("&")
}
