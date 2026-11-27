package cl.duoc.m.repository

import cl.duoc.m.model.Role
import cl.duoc.m.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.Credentials

internal class SchoolSession {
    // Esta identidad dura lo mismo que la sesión en memoria y no se escribe en SQLite.
    class Identity(val authorization: String?)

    data class Account(val identity: Identity, val user: User, val students: List<User>)

    private val _account = MutableStateFlow<Account?>(null)
    val account = _account.asStateFlow()

    fun start(user: User, password: String) {
        val authorization = if (user.role == Role.UTP) null
        else Credentials.basic(user.username, password, Charsets.UTF_8)
        _account.value = Account(Identity(authorization), user, emptyList())
    }

    fun update(user: User, students: List<User>) {
        _account.update { active ->
            if (active != null && active.user.id == user.id) active.copy(user = user, students = students) else active
        }
    }

    fun end() {
        _account.value = null
    }
}
