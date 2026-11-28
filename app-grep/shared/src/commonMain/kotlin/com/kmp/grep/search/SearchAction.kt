package com.kmp.grep.search

sealed class SearchAction {
    data class Call(val phoneNumber: String) : SearchAction()
    data class Text(val phoneNumber: String) : SearchAction()
    data class Email(val email: String) : SearchAction()
    data class OpenApp(val packageName: String) : SearchAction()
    data class OpenContact(val contactId: String) : SearchAction()
    data class WebSearch(val query: String) : SearchAction()
    data class CopyToClipboard(val text: String) : SearchAction()
}
