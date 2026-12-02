package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.SettingsDataStore
import com.example.data.local.TaskDatabase
import com.example.data.repository.TaskRepository
import com.example.ui.TaskFlowApp
import com.example.ui.TaskFlowViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = TaskDatabase.getInstance(applicationContext)
        val settingsDataStore = SettingsDataStore(applicationContext)
        val repository = TaskRepository(
            taskDao = database.taskDao(),
            settingsDataStore = settingsDataStore
        )
        val viewModel = ViewModelProvider(
            this,
            TaskFlowViewModel.Factory(repository)
        )[TaskFlowViewModel::class.java]

        setContent {
            TaskFlowApp(viewModel = viewModel)
        }
    }
}
