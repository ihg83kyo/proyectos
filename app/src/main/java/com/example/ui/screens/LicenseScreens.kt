package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BorderLight
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PitAmber
import com.example.ui.theme.PitAmberContainer
import com.example.ui.theme.PitAmberOnContainer
import com.example.ui.theme.PitCrimson
import com.example.ui.theme.PitCrimsonContainer
import com.example.ui.theme.PitEmerald
import com.example.ui.theme.PitEmeraldContainer
import com.example.ui.theme.PitEmeraldOnContainer
import com.example.ui.theme.PitWallNavy
import com.example.ui.theme.PitWallSlate
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.TextOnDarkMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.LicenseManager
import com.example.util.LicenseState

private fun copyDeviceCode(context: Context, deviceCode: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Código de Equipo", deviceCode))
}

private fun shareDeviceCode(context: Context, workshopName: String, deviceCode: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "Solicitud de activación $workshopName\nCódigo de Equipo: $deviceCode"
        )
    }
    val chooser = Intent.createChooser(sendIntent, "Compartir Código de Equipo")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
}

@Composable
fun TrialStatusBanner(
    licenseState: LicenseState,
    onOpenActivation: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!licenseState.isTrial) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenActivation)
            .testTag("trial_status_banner"),
        color = PitAmberContainer,
        border = BorderStroke(1.dp, PitAmber.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = PitAmberOnContainer,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Periodo de prueba: ${licenseState.remainingText}",
                        color = PitAmberOnContainer,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Equipo: ${licenseState.deviceCode}",
                        color = PitAmberOnContainer.copy(alpha = 0.85f),
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = PitWallNavy,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Activar",
                    color = PitAmber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun LicenseLockScreen(
    workshopName: String,
    licenseState: LicenseState,
    onActivateKey: (String) -> Boolean,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var keyInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitWallNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(PitAmber.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = PitAmber,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = workshopName.uppercase(),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = PitAmber,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Periodo de prueba finalizado",
                style = MaterialTheme.typography.headlineMedium,
                color = TextOnDark,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tus 3 días de prueba gratuita terminaron. Envía tu Código de Equipo para recibir tu llave de activación permanente. Tus datos locales siguen seguros.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextOnDarkMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Device code card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = PitWallSlate,
                border = BorderStroke(1.dp, PitAmber.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CÓDIGO DE EQUIPO",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = PitAmber,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = licenseState.deviceCode,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = TextOnDark,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.testTag("lock_device_code_text")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                copyDeviceCode(context, licenseState.deviceCode)
                                onNotify("Código de equipo copiado.")
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PitAmber.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_copy_code_button")
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_device_code),
                                tint = PitAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar", color = PitAmber, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                shareDeviceCode(context, workshopName, licenseState.deviceCode)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PitEmerald.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_share_code_button")
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.cd_share_device_code),
                                tint = PitEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enviar", color = PitEmerald, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Activation key input card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ingresar Llave de Activación",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { raw ->
                            keyInput = LicenseManager.formatKeyDisplay(raw)
                            errorMessage = null
                        },
                        label = { Text("XXXX-XXXX-XXXX-XXXX") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = PitWallNavy
                            )
                        },
                        singleLine = true,
                        isError = errorMessage != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PitWallNavy,
                            unfocusedBorderColor = BorderLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lock_license_key_input")
                    )

                    errorMessage?.let { err ->
                        Surface(
                            color = PitCrimsonContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = err,
                                color = PitCrimson,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val ok = onActivateKey(keyInput)
                            if (!ok) {
                                errorMessage = "Llave inválida para el equipo ${licenseState.deviceCode}. Verifica los caracteres."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitEmerald,
                            contentColor = PitWallNavy
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lock_activate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Activar Licencia",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LicenseActivationDialog(
    workshopName: String,
    licenseState: LicenseState,
    onDismiss: () -> Unit,
    onActivateKey: (String) -> Boolean,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var keyInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (licenseState.isActive) Icons.Rounded.VerifiedUser else Icons.Rounded.Key,
                    contentDescription = null,
                    tint = if (licenseState.isActive) PitEmeraldOnContainer else PitAmberOnContainer
                )
                Text(
                    text = if (licenseState.isActive) "Licencia Activa" else "Activar Licencia",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (licenseState.isActive) {
                    Surface(
                        color = PitEmeraldContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PitEmerald)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Equipo activado permanentemente",
                                color = PitEmeraldOnContainer,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Código: ${licenseState.deviceCode}",
                                color = PitEmeraldOnContainer,
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp
                            )
                            if (licenseState.savedKey.isNotBlank()) {
                                Text(
                                    text = "Llave: ${licenseState.savedKey}",
                                    color = PitEmeraldOnContainer,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                } else {
                    if (licenseState.isTrial) {
                        Surface(
                            color = PitAmberContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Prueba gratuita: ${licenseState.remainingText}",
                                color = PitAmberOnContainer,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                    Surface(
                        color = PitWallNavy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "CÓDIGO DE EQUIPO",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    color = PitAmber
                                )
                                Text(
                                    text = licenseState.deviceCode,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextOnDark
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        copyDeviceCode(context, licenseState.deviceCode)
                                        onNotify("Código copiado.")
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_device_code),
                                        tint = PitAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        shareDeviceCode(context, workshopName, licenseState.deviceCode)
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.cd_share_device_code),
                                        tint = PitEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = {
                            keyInput = LicenseManager.formatKeyDisplay(it)
                            errorMessage = null
                        },
                        label = { Text("Llave (XXXX-XXXX-XXXX-XXXX)") },
                        singleLine = true,
                        isError = errorMessage != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_license_key_input")
                    )

                    errorMessage?.let { err ->
                        Text(
                            text = err,
                            color = PitCrimson,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (licenseState.isActive) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = PitWallNavy)
                ) {
                    Text("Cerrar")
                }
            } else {
                Button(
                    onClick = {
                        val ok = onActivateKey(keyInput)
                        if (ok) onDismiss()
                        else errorMessage = "Llave incorrecta para este equipo."
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PitEmerald,
                        contentColor = PitWallNavy
                    ),
                    modifier = Modifier.testTag("dialog_activate_license_button")
                ) {
                    Text("Activar", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (!licenseState.isActive) {
                TextButton(onClick = onDismiss) {
                    Text("Continuar prueba", color = TextSecondary)
                }
            }
        }
    )
}
