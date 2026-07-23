package com.aj.campusalert.login

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aj.campusalert.ui.theme.AppIcons

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: (role: UserRole, userName: String, userEmail: String, schoolId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val schoolSuggestions by viewModel.schoolSuggestions.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    LaunchedEffect(uiState) {
        if (uiState is LoginUiState.Success) {
            val success = uiState as LoginUiState.Success
            onLoginSuccess(success.role, success.userName, success.userEmail, success.schoolId)
        }
    }

    val buttonAlpha by animateFloatAsState(
        targetValue = if (uiState.isLoading) 0.6f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "buttonAlpha",
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // --- Logo & Tagline ---
            Text(
                text = "🏫 CampusAlert",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Keeping Schools Safe",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            )

            Spacer(modifier = Modifier.height(32.dp))

            // --- Network Offline Banner ---
            AnimatedVisibility(
                visible = false, // TODO: Implement Network connectivity check
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut(),
            ) {
                Surface(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "No internet connection",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // --- Auth Error Banner ---
            AnimatedVisibility(
                visible = uiState is LoginUiState.Error && (uiState as? LoginUiState.Error)?.authError != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val errorState = uiState as? LoginUiState.Error
                errorState?.authError?.let { errorMsg ->
                    Surface(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = errorMsg,
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // --- Password Reset Sent Confirmation ---
            if (uiState is LoginUiState.PasswordResetSent) {
                Surface(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Password reset email sent!",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Check your inbox for instructions to reset your password.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            // --- Animated Sign In / Sign Up Form ---
            AnimatedContent(
                targetState = formState.isSignUp,
                transitionSpec = {
                    (slideInHorizontally { width -> width } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally { width -> -width } + fadeOut(tween(300)))
                },
                label = "signFormToggle",
            ) { isSignUp ->
                if (isSignUp) {
                    SignUpMultiStepContent(
                        formState = formState,
                        schoolSuggestions = schoolSuggestions,
                        uiState = uiState,
                        passwordVisible = passwordVisible,
                        onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                        onRoleSelected = { viewModel.onRoleSelected(it) },
                        onEmailChanged = { viewModel.onEmailChanged(it) },
                        onPasswordChanged = { viewModel.onPasswordChanged(it) },
                        onConfirmPasswordChanged = { viewModel.onConfirmPasswordChanged(it) },
                        onFirstNameChanged = { viewModel.onFirstNameChanged(it) },
                        onLastNameChanged = { viewModel.onLastNameChanged(it) },
                        onSchoolIdChanged = { viewModel.onSchoolIdChanged(it) },
                        onPhoneNumberChanged = { viewModel.onPhoneNumberChanged(it) },
                        onSchoolSuggestionSelected = { school ->
                            viewModel.onSchoolIdChanged(school.id)
                            viewModel.clearSchoolSuggestions()
                        },
                        onNextStep = { viewModel.goToNextStep() },
                        onPreviousStep = { viewModel.goToPreviousStep() },
                        onSignUp = { viewModel.signUp() },
                        onToggleMode = { viewModel.toggleSignUpMode() },
                    )
                } else {
                    SignInContent(
                        formState = formState,
                        uiState = uiState,
                        passwordVisible = passwordVisible,
                        buttonAlpha = buttonAlpha,
                        onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                        onEmailChanged = { viewModel.onEmailChanged(it) },
                        onPasswordChanged = { viewModel.onPasswordChanged(it) },
                        onSignIn = { viewModel.signIn() },
                        onForgotPassword = { viewModel.forgotPassword() },
                        onRememberMeChanged = { viewModel.setRememberMe(it) },
                        onToggleMode = { viewModel.toggleSignUpMode() },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ─── Sign-Up Multi-Step Content ───

@Composable
private fun SignUpMultiStepContent(
    formState: LoginFormState,
    schoolSuggestions: List<School>,
    uiState: LoginUiState,
    passwordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    onRoleSelected: (UserRole) -> Unit,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onConfirmPasswordChanged: (String) -> Unit,
    onFirstNameChanged: (String) -> Unit,
    onLastNameChanged: (String) -> Unit,
    onSchoolIdChanged: (String) -> Unit,
    onPhoneNumberChanged: (String) -> Unit,
    onSchoolSuggestionSelected: (School) -> Unit,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onSignUp: () -> Unit,
    onToggleMode: () -> Unit,
) {
    val currentStep = formState.currentStep
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Headline
        Text(
            text = "Create Account",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Step Indicator
        StepIndicator(
            currentStep = currentStep,
            totalSteps = 3,
            modifier = Modifier.padding(vertical = 8.dp),
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Animated step content
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (slideInHorizontally { width -> direction * width } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally { width -> -direction * width } + fadeOut(tween(300)))
            },
            label = "stepContent",
        ) { step ->
            when (step) {
                1 -> {
                    RoleSelectionStep(
                        selectedRole = formState.role,
                        roleError = formState.roleError,
                        onRoleSelected = onRoleSelected,
                    )
                }
                2 -> {
                    CredentialsStep(
                        formState = formState,
                        passwordVisible = passwordVisible,
                        onEmailChanged = onEmailChanged,
                        onPasswordChanged = onPasswordChanged,
                        onConfirmPasswordChanged = onConfirmPasswordChanged,
                        onTogglePasswordVisibility = onTogglePasswordVisibility,
                    )
                }
                3 -> {
                    ProfileDetailsStep(
                        formState = formState,
                        schoolSuggestions = schoolSuggestions,
                        onFirstNameChanged = onFirstNameChanged,
                        onLastNameChanged = onLastNameChanged,
                        onSchoolIdChanged = onSchoolIdChanged,
                        onPhoneNumberChanged = onPhoneNumberChanged,
                        onSchoolSuggestionSelected = onSchoolSuggestionSelected,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Navigation buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (currentStep > 1) {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onPreviousStep()
                    },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.weight(1f).height(50.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = "← Back",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Button(
                onClick = {
                    focusManager.clearFocus()
                    if (currentStep < 3) {
                        onNextStep()
                    } else {
                        onSignUp()
                    }
                },
                enabled = !uiState.isLoading,
                modifier = Modifier.weight(1f).height(50.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                shape = MaterialTheme.shapes.medium,
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = if (currentStep < 3) "Next →" else "SIGN UP",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Toggle Sign In / Sign Up
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Already have an account?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            )
            TextButton(onClick = onToggleMode) {
                Text(
                    text = "Sign In",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

// ─── Sign-In Content ───

@Composable
private fun SignInContent(
    formState: LoginFormState,
    uiState: LoginUiState,
    passwordVisible: Boolean,
    buttonAlpha: Float,
    onTogglePasswordVisibility: () -> Unit,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSignIn: () -> Unit,
    onForgotPassword: () -> Unit,
    onRememberMeChanged: (Boolean) -> Unit,
    onToggleMode: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Sign In",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = formState.email,
            onValueChange = onEmailChanged,
            label = { Text("Email") },
            isError = formState.emailError != null,
            supportingText = formState.emailError?.let { { Text(it) } },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions =
                KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = formState.password,
            onValueChange = onPasswordChanged,
            label = { Text("Password") },
            isError = formState.passwordError != null,
            supportingText = formState.passwordError?.let { { Text(it) } },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onTogglePasswordVisibility) {
                    Icon(
                        imageVector = if (passwordVisible) AppIcons.VisibilityOff else AppIcons.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions =
                KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onSignIn()
                    },
                ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )

        TextButton(
            onClick = onForgotPassword,
            modifier = Modifier.align(Alignment.Start).padding(top = 4.dp),
        ) {
            Text(
                text = "Forgot Password?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        ) {
            Checkbox(
                checked = formState.rememberMe,
                onCheckedChange = onRememberMeChanged,
            )
            Text(
                text = "Remember Me",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Button(
            onClick = {
                focusManager.clearFocus()
                onSignIn()
            },
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth().height(50.dp).alpha(buttonAlpha),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            shape = MaterialTheme.shapes.medium,
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = "SIGN IN",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Don't have an account?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            )
            TextButton(onClick = onToggleMode) {
                Text(
                    text = "Sign Up",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
