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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val context = LocalContext.current
    val firestoreRepo = remember { FirestoreRepositoryImpl() }

    val lockdownVM: LockdownViewModel =
        viewModel(
            factory =
                LockdownViewModelFactory(
                    LockdownRepositoryImpl(context),
                ),
        )
    val loginVM: com.aj.campusalert.login.LoginViewModel =
        viewModel(
            factory = LoginViewModelFactory(LoginRepositoryImpl(context)),
        )

    var isLoggedIn by remember { mutableStateOf(false) }
    var currentRole by remember { mutableStateOf(UserRole.STUDENT) }
    var userName by remember { mutableStateOf("") }
    var userEmail by remember { mutableStateOf("") }
    var isCheckingSession by remember { mutableStateOf(true) }

    val lockdownState by lockdownVM.isLockdownActive.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    // Check for existing Firebase session on app start (Bug 4 fix)
    LaunchedEffect(Unit) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val email = currentUser.email ?: ""
            userEmail = email

            val uid = currentUser.uid
            val mapping = firestoreRepo.getUserMapping(uid)
            if (mapping.isSuccess) {
                val m = mapping.getOrThrow()
                currentRole = m.role

                // Fetch the real stored name
                val nameResult = firestoreRepo.getUserDisplayName(uid, m.schoolId, m.role)
                if (nameResult.isSuccess) {
                    userName = nameResult.getOrThrow()
                } else {
                    userName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                }
                isLoggedIn = true
            } else {
                // Fallback: try legacy schoolId + role lookups
                val schoolId = firestoreRepo.getUserSchoolId(uid)
                    .getOrElse { SCHOOL_ID }
                val role = firestoreRepo.getUserRole(uid, schoolId)
                    .getOrDefault(UserRole.STUDENT)
                currentRole = role

                val nameResult = firestoreRepo.getUserDisplayName(uid, schoolId, role)
                if (nameResult.isSuccess) {
                    userName = nameResult.getOrThrow()
                } else {
                    userName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                }
                isLoggedIn = true
            }
        }
        isCheckingSession = false
    }

    // Show loading while checking session
    if (isCheckingSession) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                androidx.compose.material3.Text(
                    text = "Loading...",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        return
    }

    if (isLoggedIn) {
        when (currentRole) {
            UserRole.TEACHER -> {
                TeacherScreen(
                    lockdownState = lockdownState,
                    innerPadding = innerPadding,
                    lockdownVM = lockdownVM,
                    coroutineScope = coroutineScope,
                    onLogout = {
                        FirebaseAuth.getInstance().signOut()
                        isLoggedIn = false
                        currentRole = UserRole.STUDENT
                        userName = ""
                        userEmail = ""
                    },
                    schoolId = SCHOOL_ID,
                    userName = userName,
                    userEmail = userEmail,
                )
            }
            UserRole.STUDENT -> {
                val studentVM: StudentViewModel = viewModel(
                    factory = StudentViewModelFactory(
                        lockdownRepository = LockdownRepositoryImpl(context),
                        firestoreRepository = FirestoreRepositoryImpl(),
                        uid = FirebaseAuth.getInstance().currentUser?.uid ?: "",
                        schoolId = SCHOOL_ID,
                    ),
                )
                StudentScreen(
                    lockdownState = lockdownState,
                    innerPadding = innerPadding,
                    onLogout = {
                        FirebaseAuth.getInstance().signOut()
                        isLoggedIn = false
                        currentRole = UserRole.STUDENT
                        userName = ""
                        userEmail = ""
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
            onLoginSuccess = { role, name, email ->
                currentRole = role
                userName = name
                userEmail = email
                isLoggedIn = true
            },
        )
    }
}
