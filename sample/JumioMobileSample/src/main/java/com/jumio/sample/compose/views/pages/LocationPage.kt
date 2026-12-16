// (c) 2026 Jumio All rights reserved. US Patent App.
package com.jumio.sample.compose.views.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.locationbutton.compose.LocationButton
import androidx.core.locationbutton.compose.LocationButtonTextType
import com.jumio.sample.R
import com.jumio.sample.compose.theme.Primary
import com.jumio.sample.compose.theme.Typography
import com.jumio.sample.compose.theme.colors
import com.jumio.sample.compose.theme.dimensions
import com.jumio.sample.compose.theme.spacing
import com.jumio.sample.compose.viewModel.CustomUIViewModel
import com.jumio.sample.compose.views.atoms.PrimaryButton

/**
 * Location Page to collect the approximate location of the device, shown after the user consented and before the
 * first credential is started if the geolocation collection is required.
 *
 * Requesting the permission (prominent disclosure, permission and device location) and starting the location
 * collection are two separate steps, the SDK only takes part in the second one.
 *
 * The Android location button is the way to request a precise location that is only needed for the current session.
 * It is shown after the user consented to the prominent disclosure and asks for the permission itself.
 */
@Composable
fun LocationPage(
	viewModel: CustomUIViewModel,
	onRequestPermission: () -> Unit,
	showLocationButton: Boolean,
	onLocationButtonResult: (granted: Boolean) -> Unit,
	onClose: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val locationState by viewModel.locationState.collectAsState()
	Column(modifier = modifier.fillMaxSize()) {
		IconButton(onClick = onClose) {
			Icon(
				painter = painterResource(R.drawable.ic_close),
				contentDescription = stringResource(id = R.string.close),
				tint = MaterialTheme.colors.primary
			)
		}
		Text(
			text = stringResource(id = R.string.custom_location_title),
			style = Typography.titleLarge,
			color = MaterialTheme.colors.label,
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = MaterialTheme.spacing.large, vertical = MaterialTheme.spacing.medium)
		)
		locationState?.let {
			Text(
				text = stringResource(id = R.string.custom_location_state, it.name),
				style = Typography.titleMedium,
				color = MaterialTheme.colors.label,
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = MaterialTheme.spacing.large, vertical = MaterialTheme.spacing.medium)
			)
		}

		Spacer(modifier = Modifier.weight(1f))

		val buttonModifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small)
		PrimaryButton(
			title = stringResource(id = R.string.custom_request_permission),
			modifier = buttonModifier,
			onClick = onRequestPermission
		)
		if (showLocationButton) {
			LocationButton(
				onPermissionResult = onLocationButtonResult,
				modifier = buttonModifier.height(MaterialTheme.dimensions.minButtonHeight),
				textType = LocationButtonTextType.SharePreciseLocation,
				backgroundColor = Primary,
				textColor = Color.White,
				iconTint = Color.White,
				cornerRadius = MaterialTheme.dimensions.locationButtonCornerRadius,
				pressedCornerRadius = MaterialTheme.dimensions.locationButtonCornerRadius,
				strokeColor = Color.Transparent,
				strokeWidth = MaterialTheme.dimensions.locationButtonStrokeWidth
			)
		}
		PrimaryButton(
			title = stringResource(id = R.string.custom_start_locating),
			modifier = buttonModifier,
			onClick = viewModel::startLocating
		)
		PrimaryButton(
			title = stringResource(id = R.string.custom_start_credential),
			modifier = buttonModifier.padding(bottom = MaterialTheme.spacing.medium),
			onClick = viewModel::startWithFirstCredential
		)
	}
}
