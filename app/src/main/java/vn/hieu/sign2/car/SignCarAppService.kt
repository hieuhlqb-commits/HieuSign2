package vn.hieu.sign2.car

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import vn.hieu.sign2.SignDb

class SignCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = SignListScreen(carContext)
    }
}
class SignListScreen(ctx: androidx.car.app.CarContext) : Screen(ctx) {
    override fun onGetTemplate(): Template {
        val rows = SignDb(carContext).all().take(20).map { item ->
            Row.Builder().setTitle(item.type).addText(item.value + if(item.location.isNotBlank()) " • ${item.location}" else "").build()
        }
        val section = ItemList.Builder().apply { rows.forEach { addItem(it) } }.build()
        return ListTemplate.Builder().setTitle("HieuSign2 • Biển báo")
            .setHeaderAction(Action.APP_ICON).setSingleList(section).build()
    }
}
