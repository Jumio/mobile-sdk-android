// (c) 2026 Jumio All rights reserved. US Patent App.
package com.jumio.sample.compose.activities

import android.Manifest
import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.app.ActivityOptionsCompat
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavOptions
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.jumio.defaultui.JumioActivity
import com.jumio.sample.R
import com.jumio.sample.compose.theme.JumioTheme
import com.jumio.sample.compose.viewModel.CustomUIViewModel
import com.jumio.sample.compose.viewModel.ViewModelFactory
import com.jumio.sample.compose.views.navigation.AppNavigation
import com.jumio.sample.compose.views.pages.AcquireModeSelectionPage
import com.jumio.sample.compose.views.pages.ConfirmationPage
import com.jumio.sample.compose.views.pages.ConsentPage
import com.jumio.sample.compose.views.pages.CountryAndDocumentSelectionPage
import com.jumio.sample.compose.views.pages.DigitalIdentityPage
import com.jumio.sample.compose.views.pages.ErrorPage
import com.jumio.sample.compose.views.pages.FasterVerificationPage
import com.jumio.sample.compose.views.pages.IDFoundPage
import com.jumio.sample.compose.views.pages.LoaderPage
import com.jumio.sample.compose.views.pages.LocationPage
import com.jumio.sample.compose.views.pages.NfcScanPage
import com.jumio.sample.compose.views.pages.RejectionPage
import com.jumio.sample.compose.views.pages.ScanPage
import com.jumio.sample.compose.views.pages.UploadFileHelpPage
import com.jumio.sdk.JumioSDK
import com.jumio.sdk.credentials.JumioIDCredential
import com.jumio.sdk.enums.JumioDataCenter
import com.jumio.sdk.enums.JumioFeaturePermissions
import com.jumio.sdk.enums.JumioScanStep
import com.jumio.sdk.util.JumioDeepLinkHandler
import com.jumio.sdk.views.JumioActivityAttacher
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val TAG = "CustomUIActivity"
private const val LOCATION_INTERVAL_MS = 10_000L
private const val ANDROID_17_API_LEVEL = 37
private const val EXTRA_TOKEN = "token"
private const val EXTRA_DATACENTER = "datacenter"
private const val PERMISSION_REQUEST_CODE = 100
private const val EXTRA_CUSTOMTHEME = "customtheme"

class CustomUIActivity : ComponentActivity() {

	private val viewModel: CustomUIViewModel by viewModels {
		val token = intent.getStringExtra(EXTRA_TOKEN) as String
		val dataCenter = intent.getStringExtra(EXTRA_DATACENTER)?.let { JumioDataCenter.valueOf(it) } as JumioDataCenter
		val customTheme = intent.getIntExtra(EXTRA_CUSTOMTHEME, 0)
		ViewModelFactory(
			owner = this,
			application = this.application,
			token = token,
			dataCenter = dataCenter,
			customTheme = customTheme
		)
	}

	private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
		if (result.resultCode == RESULT_OK) {
			try {
				result.data?.let {
					val returnUri = it.data ?: throw Exception("Could not get Uri")
					contentResolver.openFileDescriptor(returnUri, "r")?.use { fileDescriptor ->
						viewModel.fileAttacher.setFileDescriptor(fileDescriptor)
					} ?: throw Exception("Could not open file descriptor")
				}
			} catch (exception: Exception) {
				showError(exception.message)
			}
		}
	}

	/**
	 * The dialogs of the location permission chain, shown by [LocationDialogs]
	 */
	private enum class LocationDialog { DISCLOSURE, PERMISSION_SETTINGS, LOCATION_OFF }

	private var locationDialog by mutableStateOf<LocationDialog?>(null)

	private var showLocationButton by mutableStateOf(false)

	private val appSettingsLauncher =
		registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
			Log.d(TAG, "Returned from the app settings")
			if (JumioSDK.hasPermissionsFor(this, JumioFeaturePermissions.LOCATION)) {
				requestDeviceLocation()
			}
		}

	private val deviceLocationResolutionLauncher =
		registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
			Log.d(TAG, "Device location turned on: ${result.resultCode == RESULT_OK}")
		}

	private val deviceLocationSettingsLauncher =
		registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
			Log.d(TAG, "Device location turned on: ${JumioSDK.isDeviceLocationEnabled(this)}")
		}

	/**
	 * Explains why the approximate location is collected before any permission is requested. The user can not
	 * dismiss it without choosing.
	 */
	private fun showProminentDisclosure() {
		if (viewModel.prominentDisclosureConsented) {
			Log.d(TAG, "Prominent disclosure already consented")
			requestLocationPermission()
		} else {
			locationDialog = LocationDialog.DISCLOSURE
		}
	}

	/**
	 * The location button requests the location permission, the user has to tap it. On Android 16 and lower the
	 * library shows the standard permission prompt instead. The result is delivered here instead of to a launcher.
	 */
	private fun onLocationButtonResult(granted: Boolean) {
		// One of the two location permissions is enough, the button may report false if only the approximate one
		// was granted
		val hasPermission = JumioSDK.hasPermissionsFor(this, JumioFeaturePermissions.LOCATION)
		Log.d(TAG, "Location button result: granted $granted, location permission available $hasPermission")
		when {
			hasPermission -> {
				Log.d(TAG, "Location permission granted")
				requestDeviceLocation()
			}
			isLocationPermissionDeniedForGood() -> locationDialog = LocationDialog.PERMISSION_SETTINGS
			else -> Log.d(TAG, "Location permission denied")
		}
	}

	/**
	 * On Android 17 and later the location button requests the precise location only, the rationale of the approximate
	 * permission is never updated by it, so only the precise permission tells if the system will not ask again.
	 * On Android 16 and lower the library requests both permissions together, so none of them may have a rationale.
	 */
	private fun isLocationPermissionDeniedForGood(): Boolean {
		val permissions = if (Build.VERSION.SDK_INT >= ANDROID_17_API_LEVEL) {
			listOf(Manifest.permission.ACCESS_FINE_LOCATION)
		} else {
			JumioFeaturePermissions.LOCATION.permissions
		}
		return permissions.none { ActivityCompat.shouldShowRequestPermissionRationale(this, it) }
	}

	/**
	 * The location button is the user's way to grant the permission, so it is shown here, after the disclosure
	 */
	private fun requestLocationPermission() {
		if (JumioSDK.hasPermissionsFor(this, JumioFeaturePermissions.LOCATION)) {
			showLocationButton = false
			requestDeviceLocation()
		} else {
			showLocationButton = true
		}
	}

	private fun openAppSettings() {
		appSettingsLauncher.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
	}

	/**
	 * The device location can not be switched on silently, the user has to do it. With Google Play services, a
	 * system dialog lets the user turn it on without leaving the app, otherwise the system settings are opened.
	 */
	private fun requestDeviceLocation() {
		if (!JumioSDK.isDeviceLocationEnabled(this)) {
			when {
				GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this) == ConnectionResult.SUCCESS ->
					requestDeviceLocationWithGooglePlayServices()
				else -> locationDialog = LocationDialog.LOCATION_OFF
			}
		}
	}

	private fun requestDeviceLocationWithGooglePlayServices() {
		// Balanced power accuracy is sufficient for the approximate location, it determines the settings that have to be on
		val locationRequest = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, LOCATION_INTERVAL_MS)
			.build()
		val settingsRequest = LocationSettingsRequest.Builder().addLocationRequest(locationRequest).build()

		LocationServices.getSettingsClient(this)
			.checkLocationSettings(settingsRequest)
			.addOnSuccessListener { Log.d(TAG, "Device location is on") }
			.addOnFailureListener { exception ->
				if (exception is ResolvableApiException) {
					Log.d(TAG, "Device location is off, asking the user to turn it on")
					// The dialog is started by a PendingIntent of Google Play services. The sender has to allow it to
					// start the activity, otherwise the system blocks it as a background activity launch.
					val options = ActivityOptionsCompat.makeBasic()
						.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
					deviceLocationResolutionLauncher.launch(IntentSenderRequest.Builder(exception.resolution).build(), options)
				} else {
					Log.d(TAG, "Device location settings can not be resolved: ${exception.message}")
					locationDialog = LocationDialog.LOCATION_OFF
				}
			}
	}

	private fun openLocationSettings() {
		deviceLocationSettingsLauncher.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
	}

	@Composable
	private fun LocationDialogs() {
		when (locationDialog) {
			LocationDialog.DISCLOSURE -> LocationAlertDialog(
				title = R.string.location_disclosure_title,
				message = R.string.location_disclosure_message,
				confirm = R.string.location_disclosure_accept,
				dismiss = R.string.location_disclosure_decline,
				onConfirm = {
					Log.d(TAG, "Prominent disclosure consent: true")
					viewModel.prominentDisclosureConsented = true
					requestLocationPermission()
				},
				onDismiss = {
					// the SDK is told about the missing consent by startLocating(false, ...) and collects nothing
					Log.d(TAG, "Prominent disclosure consent: false")
					viewModel.prominentDisclosureConsented = false
				}
			)
			LocationDialog.PERMISSION_SETTINGS -> LocationAlertDialog(
				title = R.string.location_settings_title,
				message = R.string.location_settings_message,
				confirm = R.string.location_settings_open,
				dismiss = R.string.location_settings_cancel,
				onConfirm = ::openAppSettings,
				onDismiss = { Log.d(TAG, "User did not open the app settings") }
			)
			LocationDialog.LOCATION_OFF -> LocationAlertDialog(
				title = R.string.location_off_title,
				message = R.string.location_off_message,
				confirm = R.string.location_off_turn_on,
				dismiss = R.string.location_off_close,
				onConfirm = ::openLocationSettings,
				onDismiss = { Log.d(TAG, "User did not turn on the device location") }
			)
			null -> Unit
		}
	}

	@Composable
	private fun LocationAlertDialog(
		title: Int,
		message: Int,
		confirm: Int,
		dismiss: Int,
		onConfirm: () -> Unit,
		onDismiss: () -> Unit,
	) {
		AlertDialog(
			// both buttons need to be explicit
			onDismissRequest = {},
			title = { Text(stringResource(title)) },
			text = { Text(stringResource(message)) },
			confirmButton = {
				TextButton(onClick = {
					locationDialog = null
					onConfirm()
				}) { Text(stringResource(confirm)) }
			},
			dismissButton = {
				TextButton(onClick = {
					locationDialog = null
					onDismiss()
				}) { Text(stringResource(dismiss)) }
			}
		)
	}

	private fun validatePermissions(): Boolean {
		if (JumioSDK.hasAllRequiredPermissions(this)) {
			return true
		}

		val mp = JumioSDK.getMissingPermissions(this)
		ActivityCompat.requestPermissions(this, mp, PERMISSION_REQUEST_CODE)

		return false
	}

	override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults)

		if (requestCode == PERMISSION_REQUEST_CODE &&
			(grantResults.isEmpty() || grantResults[0] != PackageManager.PERMISSION_GRANTED)
		) {
			finish()
		}
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		showLocationButton = viewModel.prominentDisclosureConsented &&
			!JumioSDK.hasPermissionsFor(this, JumioFeaturePermissions.LOCATION)
		setObserver()
		enableEdgeToEdge()
		setContent {
			JumioTheme {
				Scaffold(
					content = {
						SetContent(modifier = Modifier.consumeWindowInsets(it).padding(it))
					}
				)
			}
		}
		validatePermissions()
	}

	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)

		intent.data?.let { deepLink ->
			val activeScanPart = viewModel.currentScanPart ?: return
			JumioDeepLinkHandler.consumeForScanPart(deepLink, activeScanPart)
		}
	}

	@Composable
	fun SetContent(modifier: Modifier) {
		val navController = rememberNavController()
		LaunchedEffect(viewModel.navigationState) {
			viewModel.navigationState.collectLatest { navigationState ->
				navigationState?.let { navigationPage ->
					viewModel.navigationState.value = null
					if (viewModel.isNewCredentialStarted) {
						viewModel.isNewCredentialStarted = false
						navController.navigate(navigationPage, NavOptions.Builder().setPopUpTo(AppNavigation.Consent, false).build())
						return@collectLatest
					}
					navController.previousBackStackEntry?.destination?.let { destination ->
						if (
							(destination.hasRoute<AppNavigation.Scan>() && navigationPage == AppNavigation.Scan) ||
							(destination.hasRoute<AppNavigation.UploadFileHelp>() && navigationPage == AppNavigation.UploadFileHelp) ||
							(destination.hasRoute<AppNavigation.NfcScan>() && navigationPage == AppNavigation.NfcScan)
						) {
							navController.popBackStack()
							return@collectLatest
						}
					}
					navController.currentBackStackEntry?.destination?.let { destination ->
						if (
							(destination.hasRoute<AppNavigation.Scan>() && navigationPage == AppNavigation.Scan) ||
							(destination.hasRoute<AppNavigation.UploadFileHelp>() && navigationPage == AppNavigation.UploadFileHelp) ||
							(destination.hasRoute<AppNavigation.NfcScan>() && navigationPage == AppNavigation.NfcScan)
						) {
							return@collectLatest
						} else if (destination.hasRoute(AppNavigation.Loader::class) ||
							destination.hasRoute(AppNavigation.Error::class) ||
							destination.hasRoute(AppNavigation.Confirmation::class) ||
							destination.hasRoute(AppNavigation.Rejection::class)
						) {
							navController.navigate(navigationPage, NavOptions.Builder().setPopUpTo(destination.id, true).build())
						} else {
							navController.navigate(navigationPage, NavOptions.Builder().build())
						}
					} ?: run {
						navController.navigate(navigationPage, NavOptions.Builder().build())
					}
				}
			}
		}

		LocationDialogs()

		NavHost(navController = navController, startDestination = AppNavigation.Consent) {
			composable<AppNavigation.Consent> {
				ConsentPage(viewModel = viewModel, modifier = modifier, onClose = ::closeAndFinish)
			}
			composable<AppNavigation.Location> {
				LocationPage(
					viewModel = viewModel,
					onRequestPermission = ::showProminentDisclosure,
					showLocationButton = showLocationButton,
					onLocationButtonResult = ::onLocationButtonResult,
					onClose = ::closeAndFinish,
					modifier = modifier
				)
			}
			composable<AppNavigation.SelectCountryAndDocument> {
				CountryAndDocumentSelectionPage(viewModel = viewModel, modifier = modifier, onClose = ::closeAndFinish)
			}
			composable<AppNavigation.Scan> {
				ScanPage(viewModel = viewModel, modifier = modifier)
			}
			composable<AppNavigation.AcquireMode> {
				AcquireModeSelectionPage(
					viewModel = viewModel,
					modifier = modifier,
					onClose = ::closeAndFinish
				)
			}
			composable<AppNavigation.DigitalIdentity> {
				DigitalIdentityPage(viewModel = viewModel, modifier = modifier)
			}
			composable<AppNavigation.Confirmation> {
				ConfirmationPage(viewModel = viewModel, modifier = modifier, onClose = ::closeAndFinish)
			}
			composable<AppNavigation.Rejection> {
				RejectionPage(viewModel = viewModel, modifier = modifier, onClose = ::closeAndFinish)
			}
			composable<AppNavigation.Loader> {
				val args = it.toRoute<AppNavigation.Loader>()
				LoaderPage(title = args.title, modifier = modifier)
			}
			composable<AppNavigation.Error> {
				val args = it.toRoute<AppNavigation.Error>()
				ErrorPage(
					message = args.message,
					isRetryable = args.isRetryable,
					onRetryClick = { viewModel.onRetry() },
					onClose = ::closeAndFinish,
					modifier = modifier
				)
			}
			composable<AppNavigation.UploadFileHelp> {
				UploadFileHelpPage(
					requirements = viewModel.fileAttacher.requirements,
					onSelectFile = {
						openDocument(it)
					},
					onBack = {
						navController.popBackStack()
					},
					modifier = modifier
				)
			}
			composable<AppNavigation.NfcScan> {
				NfcScanPage(
					viewModel = viewModel,
					onClose = ::closeAndFinish,
					onBackPress = {
						viewModel.cancelCurrentScanPart()
						navController.popBackStack(AppNavigation.Scan, true)
					},
					modifier = modifier
				)
			}
			composable<AppNavigation.IDFound> {
				IDFoundPage(
					modifier = modifier,
					lookupResult =
						(viewModel.currentCredential as? JumioIDCredential)?.lookupResult ?: return@composable,
					isFasterVerificationEnabled = (viewModel.currentCredential as? JumioIDCredential)?.fasterVerification != null,
					onContinue = { viewModel.userConsentedForLookupResult(true) },
					onScanManually = { viewModel.userConsentedForLookupResult(false) },
					onBackPress = {
						if ((viewModel.currentCredential as? JumioIDCredential)?.fasterVerification != null) {
							navController.popBackStack()
						} else {
							navController.popBackStack(AppNavigation.Scan, true)
							viewModel.currentCredential?.cancel()
							viewModel.startWithFirstCredential()
						}
					}
				)
			}
			composable<AppNavigation.FasterVerification> {
				FasterVerificationPage(
					modifier = modifier,
					fasterVerification = (viewModel.currentCredential as? JumioIDCredential)?.fasterVerification
						?: return@composable,
					onContinue = { viewModel.userConsentedForFasterVerification(true) },
					onScanManually = { viewModel.userConsentedForFasterVerification(false) },
					onBackPress = {
						navController.popBackStack(AppNavigation.Scan, true)
						viewModel.currentCredential?.cancel()
						viewModel.startWithFirstCredential()
					}
				)
			}
		}
	}

	private fun openDocument(intent: Intent) {
		try {
			launcher.launch(intent)
		} catch (exception: Exception) {
			showError(exception.message)
		}
	}

	private fun showError(message: String?) {
		Toast.makeText(this, message ?: "Unknown Error", Toast.LENGTH_LONG).show()
	}

	private fun setObserver() {
		lifecycleScope.launch {
			viewModel.workflowResult.collectLatest { jumioResult ->
				jumioResult?.let {
					val data = Intent()
					data.putExtra(JumioActivity.EXTRA_RESULT, it)
					setResult(RESULT_OK, data)
					finish()
				}
			}
		}
		lifecycleScope.launch {
			viewModel.scanStepEvent.collectLatest { jumioScanStep ->
				jumioScanStep?.let { scanStep ->
					if (scanStep == JumioScanStep.ATTACH_ACTIVITY) {
						viewModel.currentScanPart?.let { JumioActivityAttacher(this@CustomUIActivity).attach(it) }
					}
				}
			}
		}
	}

	private fun closeAndFinish() {
		viewModel.finishController()
		finish()
	}

	override fun onDestroy() {
		viewModel.finishController()
		super.onDestroy()
	}

	companion object {
		@JvmStatic
		fun start(
			activity: Activity,
			activityResultLauncher: ActivityResultLauncher<Intent>,
			token: String,
			dataCenter: JumioDataCenter,
			customTheme: Int,
		) {
			require(token.isNotEmpty()) { "Token needs to be set" }

			val intent = Intent(activity, CustomUIActivity::class.java).apply {
				putExtra(EXTRA_TOKEN, token)
				putExtra(EXTRA_DATACENTER, dataCenter.toString())
				putExtra(EXTRA_CUSTOMTHEME, customTheme)
			}

			activityResultLauncher.launch(intent)
		}
	}
}
