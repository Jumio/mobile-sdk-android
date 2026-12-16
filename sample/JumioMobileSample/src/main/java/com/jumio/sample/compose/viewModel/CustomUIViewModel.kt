// (c) 2026 Jumio All rights reserved. US Patent App.
package com.jumio.sample.compose.viewModel

import android.app.Application
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.jumio.sample.R
import com.jumio.sample.compose.views.navigation.AppNavigation
import com.jumio.sdk.JumioSDK
import com.jumio.sdk.consent.JumioConsentItem
import com.jumio.sdk.controller.JumioController
import com.jumio.sdk.credentials.JumioCredential
import com.jumio.sdk.credentials.JumioCredentialInfo
import com.jumio.sdk.credentials.JumioDocumentCredential
import com.jumio.sdk.credentials.JumioFaceCredential
import com.jumio.sdk.credentials.JumioIDCredential
import com.jumio.sdk.data.JumioTiltState
import com.jumio.sdk.document.JumioDocument
import com.jumio.sdk.document.JumioDocumentInfo
import com.jumio.sdk.enums.JumioConsentType
import com.jumio.sdk.enums.JumioCredentialPart
import com.jumio.sdk.enums.JumioDataCenter
import com.jumio.sdk.enums.JumioLocationError
import com.jumio.sdk.enums.JumioLocationState
import com.jumio.sdk.enums.JumioScanMode
import com.jumio.sdk.enums.JumioScanStep
import com.jumio.sdk.enums.JumioScanUpdate
import com.jumio.sdk.error.JumioError
import com.jumio.sdk.exceptions.SDKNotConfiguredException
import com.jumio.sdk.handler.JumioConfirmationHandler
import com.jumio.sdk.handler.JumioRejectHandler
import com.jumio.sdk.interfaces.JumioControllerInterface
import com.jumio.sdk.interfaces.JumioLocationInterface
import com.jumio.sdk.interfaces.JumioScanPartInterface
import com.jumio.sdk.result.JumioResult
import com.jumio.sdk.retry.JumioRetryReason
import com.jumio.sdk.scanpart.JumioAddonScanPartConfiguration
import com.jumio.sdk.scanpart.JumioScanPart
import com.jumio.sdk.termsofuse.JumioTermsOfUse
import com.jumio.sdk.views.JumioFileAttacher
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CustomUIViewModel"
val USA_COUNTRY_CODES = listOf("USA", "CAN")

class CustomUIViewModel(
	val savedStateHandle: SavedStateHandle,
	application: Application,
	token: String,
	dataCenter: JumioDataCenter,
	customTheme: Int,
) : AndroidViewModel(application), JumioControllerInterface, JumioScanPartInterface, JumioLocationInterface {

	val consentPageLoaderState = MutableStateFlow(false)
	val locationState = MutableStateFlow<JumioLocationState?>(null)
	var prominentDisclosureConsented: Boolean
		get() = savedStateHandle["prominentDisclosureConsented"] ?: false
		set(value) = savedStateHandle.set("prominentDisclosureConsented", value)
	val navigationState = MutableStateFlow<AppNavigation?>(null)

	val confirmationHandler: JumioConfirmationHandler = JumioConfirmationHandler()
	val rejectHandler: JumioRejectHandler = JumioRejectHandler()
	val fileAttacher = JumioFileAttacher()
	private var jumioError: JumioError? = null
	private var retryReason: JumioRetryReason? = null

	private var jumioController: JumioController? = null

	val credentialInfoList = MutableStateFlow<List<JumioCredentialInfo>>(emptyList())
	var currentCredential: JumioCredential? = null
		private set

	private var currentCredentialPart: JumioCredentialPart? = null
	var currentScanPart: JumioScanPart? = null
	var countryList: List<String> = listOf()
		private set
	val documentList = MutableStateFlow<List<JumioDocument>>(listOf())

	val scanStepEvent = MutableStateFlow<JumioScanStep?>(null)
	val scanUpdateEvent = MutableStateFlow<Pair<JumioScanUpdate, Any?>?>(null)

	private var currentCredentialInfo: JumioCredentialInfo?
		get() = savedStateHandle["currentCredentialInfo"]
		set(value) = savedStateHandle.set("currentCredentialInfo", value)

	var selectedCountry: String
		get() = savedStateHandle["selectedCountry"] ?: ""
		private set(value) = savedStateHandle.set("selectedCountry", value)
	val consentItems = MutableStateFlow<List<JumioConsentItem>>(emptyList())
	val termsOfUse = MutableStateFlow<JumioTermsOfUse?>(null)
	val scanAlignmentState = MutableStateFlow("")
	val extractionProgress = MutableStateFlow<Float?>(null)
	val flipDocument = MutableStateFlow("")
	val workflowResult = MutableStateFlow<JumioResult?>(null)
	var isNewCredentialStarted = false
	var scannedDocumentInfo: JumioDocumentInfo? = null
		private set
	var currentDocument: JumioDocument? = null
		private set
	val isUsa: Boolean
		get() = scannedDocumentInfo?.issuingCountry?.uppercase() in USA_COUNTRY_CODES
	var isNfcSkippable: Boolean = false
		private set
	private var isCredentialConfigured: Boolean = false

	init {
		val jumioSDKHandle = savedStateHandle.get<Bundle>("jumioSDK")
		savedStateHandle.setSavedStateProvider("jumioSDK") {
			val data = Bundle()
			jumioController?.persist(data)
			data
		}
		val jumioSDK = JumioSDK(application.applicationContext).apply {
			this.token = token
			this.dataCenter = dataCenter
			if (customTheme != 0) {
				customThemeId = customTheme
			}
		}
		if (jumioSDKHandle == null) {
			consentPageLoaderState.value = true
			jumioController = jumioSDK.start(application, this)
		} else {
			jumioSDK.restore(
				getApplication(),
				jumioSDKHandle,
				this,
				this
			) { controller, credentials, activeCredential, activeScanPart, termsOfUse ->
				jumioController = controller
				credentialInfoList.value = credentials
				currentCredential = activeCredential
				currentScanPart = activeScanPart
				onInitialized(credentials, controller.getUnconsentedItems(), termsOfUse)
				startCredential()
			}
		}
	}

	override fun onInitialized(
		credentials: List<JumioCredentialInfo>,
		consentItems: List<JumioConsentItem>?,
		termsOfUse: JumioTermsOfUse?,
	) {
		this.credentialInfoList.value = if (credentials.distinctBy { it.order }.size == 1) {
			credentials
		} else {
			credentials.sortedBy { it.order }
		}
		this.consentItems.value = consentItems ?: listOf()
		this.termsOfUse.value = termsOfUse
		consentItems?.forEach { consentItem ->
			if (consentItem.type == JumioConsentType.PASSIVE) {
				jumioController?.userConsented(consentItem, true)
			}
		}
		consentPageLoaderState.value = false
	}

	override fun onError(error: JumioError) {
		Log.e(TAG, "onError ${error.message}")
		this.jumioError = error
		val errorMessage = "onError ${error.code} ${error.message} retry-able: ${if (error.isRetryable) "true" else "false"}"
		navigationState.value = AppNavigation.Error(errorMessage, error.isRetryable)
	}

	/**
	 * The workflow is now finished and the [result] can be consumed
	 */
	override fun onFinished(result: JumioResult) {
		Log.d(TAG, "onFinished")
		workflowResult.value = result
	}

	override fun onUpdate(jumioScanUpdate: JumioScanUpdate, data: Any?) {
		Log.d(TAG, "onUpdate $jumioScanUpdate $data")
		when (jumioScanUpdate) {
			JumioScanUpdate.CENTER_ID,
			JumioScanUpdate.CENTER_FACE,
			JumioScanUpdate.LEVEL_EYES_AND_DEVICE,
			JumioScanUpdate.HOLD_STRAIGHT,
			JumioScanUpdate.MOVE_CLOSER,
			JumioScanUpdate.TOO_CLOSE,
			JumioScanUpdate.HOLD_STILL,
			JumioScanUpdate.ROTATE,
			JumioScanUpdate.MOVE_FACE_CLOSER,
			JumioScanUpdate.FACE_TOO_CLOSE,
			JumioScanUpdate.MOVE_FACE_INTO_FRAME,
			JumioScanUpdate.TILT_FACE_UP,
			JumioScanUpdate.TILT_FACE_DOWN,
			JumioScanUpdate.TILT_FACE_LEFT,
			JumioScanUpdate.TILT_FACE_RIGHT,
			JumioScanUpdate.IMAGE_ANALYSIS,
			-> {
				scanAlignmentState.value = jumioScanUpdate.name
			}
			JumioScanUpdate.TILT -> {
				scanAlignmentState.value = (data as? JumioTiltState)?.let {
					"${jumioScanUpdate.name} currentAngle = ${it.currentAngle} targetAngle = ${it.targetAngle}"
				} ?: run {
					jumioScanUpdate.name
				}
			}
			JumioScanUpdate.EXTRACTION_PROGRESS -> {
				extractionProgress.value = (data as? Float)?.coerceIn(0f, 1f)
			}
			JumioScanUpdate.FALLBACK -> {
				extractionProgress.value = null
			}
			else -> {
				scanAlignmentState.value = ""
			}
		}
		scanUpdateEvent.value = Pair(jumioScanUpdate, data)
	}

	override fun onScanStep(jumioScanStep: JumioScanStep, data: Any?) {
		Log.d(TAG, "onScanStep $jumioScanStep $data")
		val context = getApplication<Application>().applicationContext
		scanStepEvent.value = jumioScanStep
		when (jumioScanStep) {
			JumioScanStep.PREPARE -> {
				navigationState.value =
					AppNavigation.Loader(title = context.getString(R.string.loading))
			}

			JumioScanStep.STARTED -> {
				// Hide loader
				extractionProgress.value = null
				scanAlignmentState.value = ""
			}

			JumioScanStep.ATTACH_ACTIVITY -> {}

			JumioScanStep.ATTACH_FILE -> {
				currentScanPart?.let { fileAttacher.attach(it) }
				navigationState.value = AppNavigation.UploadFileHelp
			}

			JumioScanStep.SCAN_VIEW -> {
				setUpScanView()
			}

			JumioScanStep.IMAGE_TAKEN -> {
				// Nothing to do in the custom ui implementation
			}

			JumioScanStep.NEXT_PART -> {
				extractionProgress.value = null
				scanAlignmentState.value = ""
				navigationState.value = AppNavigation.Scan
				flipDocument.value = if (data == JumioCredentialPart.ADDITIONAL_PART) {
					currentScanPart?.additionalPart?.pageNumber?.let {
						context.getString(R.string.capture_additional_page_number, it)
					} ?: context.getString(R.string.capture_additional_page)
				} else {
					context.getString(R.string.flip_document) + " $data"
				}
				viewModelScope.launch(Dispatchers.Main) {
					delay(3000.milliseconds)
					flipDocument.value = ""
				}
			}

			JumioScanStep.PROCESSING -> {
				navigationState.value =
					AppNavigation.Loader(title = context.getString(R.string.processing))
			}

			JumioScanStep.CONFIRMATION_VIEW -> {
				navigationState.value = AppNavigation.Confirmation
			}

			JumioScanStep.REJECT_VIEW -> {
				// To display granular feedback, check against the values provided in [com.jumio.sdk.reject.JumioRejectReason]
				//
				// when(data) {
				//   JumioRejectReason.BLURRY -> ...
				//   JumioRejectReason.DIGITAL_COPY -> ...
				//   ...
				// }
				currentScanPart?.let {
					rejectHandler.attach(it)
				}
				navigationState.value = AppNavigation.Rejection
			}

			JumioScanStep.RETRY -> {
				extractionProgress.value = null
				retryReason = data as? JumioRetryReason
				val errorMessage = retryReason?.let { "${it.code}\n${it.message}" } ?: "Unknown Error"
				navigationState.value = AppNavigation.Error(
					message = errorMessage,
					isRetryable = true
				)
			}

			JumioScanStep.CAN_FINISH -> {
				extractionProgress.value = null
				finishScanPartAndContinue()
			}

			JumioScanStep.ADDON_SCAN_PART -> {
				(data as? JumioAddonScanPartConfiguration)?.let {
					scannedDocumentInfo = it.documentInfo
					isNfcSkippable = it.skippable
				}
			}

			JumioScanStep.DIGITAL_IDENTITY_VIEW -> {
				setUpScanView()
			}

			JumioScanStep.THIRD_PARTY_VERIFICATION -> {
				navigationState.value =
					AppNavigation.Loader(title = context.getString(R.string.verifying))
			}
		}
	}

	override fun onCleared() {
		super.onCleared()
		// Must be called independently of isComplete as long as the workflow is not finished or canceled (no-op after)
		jumioController?.stop()
	}

	override fun location(state: JumioLocationState, error: JumioLocationError?) {
		Log.d(TAG, "Location state: $state${error?.let { " - $it" }.orEmpty()}")
		locationState.value = state
		when (state) {
			JumioLocationState.LOCATING -> Unit
			JumioLocationState.FINISHED -> startWithFirstCredential()
			JumioLocationState.ERROR -> Toast.makeText(getApplication(), error?.name, Toast.LENGTH_LONG).show()
		}
	}

	fun startLocating() {
		jumioController?.startLocating(prominentDisclosureConsented, this)
	}

	fun onConsentItemToggle(consentItem: JumioConsentItem, isChecked: Boolean) {
		if (consentItem.type == JumioConsentType.ACTIVE) {
			jumioController?.userConsented(consentItem, isChecked)
		}
	}

	fun userConsentedForFasterVerification(userConsent: Boolean) {
		(currentCredential as? JumioIDCredential)?.let { iDCredential ->
			iDCredential.fasterVerification?.legalStatement?.let { legalStatement ->
				iDCredential.userConsented(legalStatement, userConsent)
				if (userConsent) {
					navigationState.value = AppNavigation.IDFound
					return
				}
			}
		}
		startCredential(true)
	}

	fun userConsentedForLookupResult(userConsent: Boolean) {
		(currentCredential as? JumioIDCredential)?.let { iDCredential ->
			iDCredential.lookupResult?.legalStatement?.let { legalStatement ->
				iDCredential.userConsented(legalStatement, userConsent)
				if (userConsent) {
					continueWithNextPart()
					return
				}
			}
		}
		startCredential(true)
	}

	fun onUiEvent(uiEvent: CustomUIEvent) {
		Log.d(TAG, "onUiEvent $uiEvent")
		when (uiEvent) {
			is CustomUIEvent.StartClicked -> {
				if (jumioController?.isLocationRequired == true &&
					locationState.value != JumioLocationState.FINISHED &&
					jumioController?.getUnconsentedItems()?.isEmpty() == true
				) {
					navigationState.value = AppNavigation.Location
				} else {
					startWithFirstCredential()
				}
			}
			is CustomUIEvent.CountrySelected -> {
				selectedCountry = uiEvent.country
				if (currentCredential is JumioIDCredential) {
					val idCredential = currentCredential as JumioIDCredential
					documentList.value = idCredential.getPhysicalDocumentsForCountry(selectedCountry) +
						idCredential.getDigitalDocumentsForCountry(selectedCountry)
				}
			}
			is CustomUIEvent.DocumentSelected -> {
				currentDocument = uiEvent.document
				(currentCredential as? JumioIDCredential)?.let {
					it.setConfiguration(selectedCountry, uiEvent.document)
					startScanPartWith(it.credentialParts.first())
				}
			}
			is CustomUIEvent.AcquireModeClicked -> {
				(currentCredential as? JumioDocumentCredential)?.let {
					it.setConfiguration(uiEvent.mode)
					startScanPartWith(it.credentialParts.first())
				}
			}
		}
	}

	fun startWithFirstCredential() {
		if (jumioController?.getUnconsentedItems()?.isNotEmpty() == true) {
			Log.d(TAG, "User consent is missing")
			return
		}
		Log.d(TAG, "User consented to all consent items")
		try {
			// cancel the credential here in case it is the first one...
			try {
				currentCredential?.cancel()
			} catch (e: Exception) {
				// Current credential cannot be canceled, ignore the error
				Log.e(TAG, e.message ?: "credential cancel failed")
			}
			currentCredentialInfo = credentialInfoList.value.firstOrNull()
			currentCredential = currentCredentialInfo?.let { jumioController?.start(it) }
			isCredentialConfigured = currentCredential?.isConfigured ?: false
			startCredential()
		} catch (e: IllegalArgumentException) {
			// Current credential could not be started
			Log.e(TAG, e.message ?: "credential start failed")
			Toast.makeText(getApplication(), e.message, Toast.LENGTH_LONG).show()
		} catch (e: SDKNotConfiguredException) {
			Log.e(TAG, e.message ?: "SDKNotConfiguredException")
		}
	}

	fun startCredential(skipLookUpResult: Boolean = false) {
		val currentCredential = currentCredential ?: return
		val idCredential = currentCredential as? JumioIDCredential
		val showsReusableIdentityStep = jumioController?.isReusableIdentity == true && !skipLookUpResult

		when {
			showsReusableIdentityStep && idCredential?.fasterVerification != null -> {
				navigationState.value = AppNavigation.FasterVerification
			}
			showsReusableIdentityStep && idCredential?.lookupResult != null -> {
				navigationState.value = AppNavigation.IDFound
			}
			isCredentialConfigured -> {
				isNewCredentialStarted = true
				startScanPartWith(currentCredential.credentialParts.first())
			}
			currentCredential is JumioIDCredential -> {
				isNewCredentialStarted = true
				countryList = currentCredential.supportedCountries.sorted()
				selectedCountry = currentCredential.suggestedCountry ?: ""
				documentList.value = currentCredential.getPhysicalDocumentsForCountry(selectedCountry) +
					currentCredential.getDigitalDocumentsForCountry(selectedCountry)
				navigationState.value = AppNavigation.SelectCountryAndDocument
			}
			currentCredential is JumioDocumentCredential -> {
				isNewCredentialStarted = true
				navigationState.update { AppNavigation.AcquireMode }
			}
			currentCredential is JumioFaceCredential -> {
				isNewCredentialStarted = true
				startScanPartWith(currentCredential.credentialParts.first())
			}
		}
	}

	private fun startScanPartWith(credentialPart: JumioCredentialPart) {
		// Init scan part and start scan
		try {
			try {
				currentScanPart?.cancel()
			} catch (e: Exception) {
				// Current credential cannot be canceled, ignore the error
				Log.e(TAG, e.message ?: "scan part cancel failed")
			}
			currentCredentialPart = credentialPart
			currentScanPart = currentCredential?.initScanPart(credentialPart, this)
			currentScanPart?.start()
		} catch (exception: Exception) {
			// Invalid arguments on initializing the scan part
			Log.e(TAG, "${exception.message}")
		}
	}

	private fun finishScanPartAndContinue() {
		try {
			currentScanPart?.finish()
			currentScanPart = currentCredential?.getAddonPart()
			if (currentScanPart == null) {
				continueWithNextPart()
			} else {
				navigationState.value = AppNavigation.NfcScan
				currentScanPart?.start()
			}
		} catch (exception: SDKNotConfiguredException) {
			Log.e(TAG, "${exception.message}")
		} catch (exception: IllegalArgumentException) {
			Log.e(TAG, "${exception.message}")
		}
	}

	fun continueWithNextPart() {
		try {
			if (currentCredential?.isComplete == true) {
				currentCredential?.finish()
				continueWithNextCredential()
				return
			}
			val currentPart = currentCredentialPart ?: return
			val availableParts = currentCredential?.credentialParts ?: return

			val nextIndex = availableParts.indexOf(currentPart) + 1
			if (nextIndex != 0 && availableParts.size > nextIndex) {
				startScanPartWith(availableParts[nextIndex])
			}
		} catch (exception: SDKNotConfiguredException) {
			Log.e(TAG, "${exception.message}")
		} catch (exception: IllegalArgumentException) {
			Log.e(TAG, "${exception.message}")
		}
	}

	private fun continueWithNextCredential() {
		if (currentCredentialInfo?.id == credentialInfoList.value.last().id) {
			// Finish the controller and continue with upload view
			currentCredential = null
			navigationState.value =
				AppNavigation.Loader(title = getApplication<Application>().applicationContext.getString(R.string.uploading))
			jumioController?.finish()
		} else {
			val nextIndex = (credentialInfoList.value.indexOfFirst { it.id == currentCredentialInfo?.id }).plus(1)
			currentCredentialInfo = credentialInfoList.value[nextIndex]
			currentCredential = currentCredentialInfo?.let { jumioController?.start(it) }
			isCredentialConfigured = currentCredential?.isConfigured ?: false
			startCredential()
		}
	}

	private fun setUpScanView() = when (currentScanPart?.scanMode) {
		JumioScanMode.WEB -> {
			navigationState.value = AppNavigation.DigitalIdentity
		}
		JumioScanMode.NFC -> {
			navigationState.value = AppNavigation.NfcScan
		}
		else -> {
			navigationState.value = AppNavigation.Scan
		}
	}

	fun onRetry() {
		if (scanStepEvent.value == JumioScanStep.RETRY) {
			retryReason?.let {
				currentScanPart?.retry(it)
				retryReason = null
				scanUpdateEvent.value = null
				if (currentScanPart?.scanMode == JumioScanMode.NFC) {
					navigationState.value = AppNavigation.NfcScan
				}
			}
		} else {
			jumioError?.let {
				try {
					jumioController?.retry(it)
					navigationState.value = AppNavigation.Consent
				} catch (exception: IllegalArgumentException) {
					showError(exception.message)
				} catch (exception: SDKNotConfiguredException) {
					showError(exception.message)
				}
			}
		}
	}

	private fun showError(message: String?) {
		Toast.makeText(getApplication(), message ?: "Unknown Error", Toast.LENGTH_LONG).show()
	}

	fun finishController() {
		try {
			currentScanPart?.cancel()
			jumioController?.cancel()
		} catch (e: SDKNotConfiguredException) {
			Log.e(TAG, e.message ?: "SDKNotConfiguredException")
		} catch (e: IllegalArgumentException) {
			Log.e(TAG, e.message ?: "IllegalArgumentException")
		}
	}

	fun skipAddonPart() {
		cancelCurrentScanPart()
		continueWithNextPart()
	}

	fun cancelCurrentScanPart() {
		try {
			currentScanPart?.cancel()
			currentScanPart = null
		} catch (exception: SDKNotConfiguredException) {
			Log.e(TAG, exception.message ?: "SDKNotConfiguredException")
		}
	}
}
