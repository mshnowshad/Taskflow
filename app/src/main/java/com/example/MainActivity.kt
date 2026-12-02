package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.SettingsDataStore
import com.example.data.local.TaskDatabase
import com.example.data.repository.TaskRepository
import com.example.notifications.TaskReminderManager
import com.example.ui.TaskFlowApp
import com.example.ui.TaskFlowViewModel

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: TaskFlowViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = TaskDatabase.getInstance(applicationContext)
        val settingsDataStore = SettingsDataStore(applicationContext)
        val reminderManager = TaskReminderManager(applicationContext)
        val repository = TaskRepository(
            taskDao = database.taskDao(),
            settingsDataStore = settingsDataStore,
            reminderScheduler = reminderManager
        )
        viewModel = ViewModelProvider(
            this,
            TaskFlowViewModel.Factory(repository)
        )[TaskFlowViewModel::class.java]

        handleNotificationIntent(intent)

        setContent {
            TaskFlowApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val taskId = intent?.getLongExtra(TaskReminderManager.EXTRA_OPEN_TASK_ID, -1L) ?: -1L
        if (taskId > 0L) {
            viewModel.openTaskFromNotification(taskId)
            intent?.removeExtra(TaskReminderManager.EXTRA_OPEN_TASK_ID)
        }
    }
}
