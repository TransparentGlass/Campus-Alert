package com.aj.campusalert

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aj.campusalert.data.FirestoreRepositoryImpl
import com.aj.campusalert.login.LoginRepositoryImpl
import com.aj.campusalert.login.LoginScreen
import com.aj.campusalert.login.LoginViewModelFactory
import com.aj.campusalert.login.UserRole
import com.aj.campusalert.student.StudentScreen
import com.aj.campusalert.student.StudentViewModel
import com.aj.campusalert.student.StudentViewModelFactory
import com.aj.campusalert.teacher.TeacherScreen
import com.aj.campusalert.ui.theme.CampusAlertTheme
import com.google.firebase.auth.FirebaseAuth

private const val SCHOOL_ID = "School 123"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        checkAndRequestNotificationPerms()
        setContent {
            CampusAlertTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(innerPadding = innerPadding)
                }
            }
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { isGranted: Boolean ->
            if (!isGranted) {
                Log.w("Permissions", "Notification permission denied")
            }
        }

    private fun checkAndRequestNotificationPerms() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED -> {}

            ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) -> {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

            !ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS).let {
                it == PackageManager.PERMISSION_GRANTED
            } -> {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun MainScreen(innerPadding: PaddingValues) {
    val lockdownVM: LockdownViewModel =
        viewModel(
            factory =
                LockdownViewModelFactory(
                    LockdownRepositoryImpl(LocalContext.current),
                ),
        )
    val loginVM: com.aj.campusalert.login.LoginViewModel =
        viewModel(
            factory = LoginViewModelFactory(LoginRepositoryImpl(LocalContext.current)),
        )
    var isLoggedIn by remember { mutableStateOf(false) }
    var currentRole by remember { mutableStateOf(UserRole.STUDENT) }
    val lockdownState by lockdownVM.isLockdownActive.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    if (isLoggedIn) {
        when (currentRole) {
            UserRole.TEACHER -> {
                val currentUser = FirebaseAuth.getInstance().currentUser
                val userEmail = currentUser?.email ?: ""
                val userName = userEmail.substringBefore("@").replaceFirstChar { it.uppercase() }

                TeacherScreen(
                    lockdownState = lockdownState,
                    innerPadding = innerPadding,
                    lockdownVM = lockdownVM,
                    coroutineScope = coroutineScope,
                    onLogout = {
                        FirebaseAuth.getInstance().signOut()
                        isLoggedIn = false
                    },
                    schoolId = SCHOOL_ID,
                    userName = userName,
                    userEmail = userEmail,
                )
            }
            UserRole.STUDENT -> {
                val currentUser = FirebaseAuth.getInstance().currentUser
                val userEmail = currentUser?.email ?: ""
                val userName = userEmail.substringBefore("@").replaceFirstChar { it.uppercase() }

                val studentVM: StudentViewModel = viewModel(
                    factory = StudentViewModelFactory(
                        lockdownRepository = LockdownRepositoryImpl(LocalContext.current),
                        firestoreRepository = FirestoreRepositoryImpl(),
                        uid = currentUser?.uid ?: "",
                        schoolId = SCHOOL_ID,
                    ),
                )
                StudentScreen(
                    lockdownState = lockdownState,
                    innerPadding = innerPadding,
                    onLogout = {
                        FirebaseAuth.getInstance().signOut()
                        isLoggedIn = false
                    },
                    viewModel = studentVM,
                    userName = userName,
                    userEmail = userEmail,
                )
            }
        }
    } else {
        LoginScreen(
            viewModel = loginVM,
            onLoginSuccess = { role ->
                currentRole = role
                isLoggedIn = true
            },
        )
    }
}
