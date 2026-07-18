package com.aj.campusalert.login

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp


/**
 * Step 3 of the sign-up flow — Profile Details.
 * First Name, Last Name, School ID (with auto-suggest dropdown), and Phone Number.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDetailsStep(
    formState: LoginFormState,
    schoolSuggestions: List<School>,
    onFirstNameChanged: (String) -> Unit,
    onLastNameChanged: (String) -> Unit,
    onSchoolIdChanged: (String) -> Unit,
    onPhoneNumberChanged: (String) -> Unit,
    onSchoolSuggestionSelected: (School) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var schoolDropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        // --- First Name ---
        OutlinedTextField(
            value = formState.firstName,
            onValueChange = onFirstNameChanged,
            label = { Text("First Name") },
            isError = formState.firstNameError != null,
            supportingText = formState.firstNameError?.let { { Text(it) } },
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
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

        // --- Last Name ---
        OutlinedTextField(
            value = formState.lastName,
            onValueChange = onLastNameChanged,
            label = { Text("Last Name") },
            isError = formState.lastNameError != null,
            supportingText = formState.lastNameError?.let { { Text(it) } },
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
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

        // --- School ID with Auto-Suggest ---
        ExposedDropdownMenuBox(
            expanded = schoolDropdownExpanded && schoolSuggestions.isNotEmpty(),
            onExpandedChange = { schoolDropdownExpanded = it },
        ) {
            OutlinedTextField(
                value = formState.schoolId,
                onValueChange = { newValue ->
                    onSchoolIdChanged(newValue)
                    schoolDropdownExpanded = newValue.isNotEmpty()
                },
                label = { Text("School ID") },
                isError = formState.schoolIdError != null,
                supportingText = formState.schoolIdError?.let { { Text(it) } }
                    ?: run {
                        if (formState.schoolId.isNotEmpty() && schoolSuggestions.isEmpty()) {
                            { Text("School not found? Type your ID manually", style = MaterialTheme.typography.bodySmall) }
                        } else null
                    },
                trailingIcon = {
                    Text(
                        text = "🔍",
                        modifier = Modifier.padding(end = 8.dp),
                    )
                },
                keyboardOptions =
                    KeyboardOptions(
                        imeAction = ImeAction.Next,
                    ),
                keyboardActions =
                    KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().menuAnchor(),
                shape = MaterialTheme.shapes.medium,
            )

            ExposedDropdownMenu(
                expanded = schoolDropdownExpanded && schoolSuggestions.isNotEmpty(),
                onDismissRequest = { schoolDropdownExpanded = false },
            ) {
                schoolSuggestions.forEach { school ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = school.id,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = school.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        onClick = {
                            onSchoolSuggestionSelected(school)
                            schoolDropdownExpanded = false
                        },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- Phone Number ---
        OutlinedTextField(
            value = formState.phoneNumber,
            onValueChange = onPhoneNumberChanged,
            label = { Text("Phone Number") },
            isError = formState.phoneNumberError != null,
            supportingText = formState.phoneNumberError?.let { { Text(it) } },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions =
                KeyboardActions(
                    onDone = { focusManager.clearFocus() },
                ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )
    }
}
