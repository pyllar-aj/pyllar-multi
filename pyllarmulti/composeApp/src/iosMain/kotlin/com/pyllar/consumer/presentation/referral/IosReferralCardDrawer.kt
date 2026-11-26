package com.pyllar.consumer.presentation.referral

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.ExperimentalResourceApi
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import platform.QuartzCore.CAGradientLayer
import platform.UIKit.*
import pyllar.composeapp.generated.resources.Res

@OptIn(ExperimentalForeignApi::class)
object IosReferralCardDrawer {

    @OptIn(ExperimentalResourceApi::class)
    private fun loadGoldSilverImage(): UIImage? {
        // 1. Try Compose Resources
        try {
            val bytes = runBlocking { Res.readBytes("drawable/gold_silver.png") }
            if (bytes.isNotEmpty()) {
                val nsData = bytes.usePinned { pinned ->
                    NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong())
                }
                val img = UIImage.imageWithData(nsData)
                if (img != null) return img
            }
        } catch (_: Throwable) {}

        // 2. Try UIImage.imageNamed
        UIImage.imageNamed("gold_silver")?.let { return it }
        UIImage.imageNamed("gold_silver.png")?.let { return it }

        return null
    }

    fun createCardImage(@Suppress("UNUSED_PARAMETER") referralCode: String = ""): UIImage? {
        val width = 1080.0
        val height = 640.0
        val horizontalPadding = 56.0

        val container = UIView(frame = CGRectMake(0.0, 0.0, width, height))
        container.layer.cornerRadius = 36.0
        container.layer.masksToBounds = true

        // 1. Background linear gradient (#0C3320 to #04190F)
        val gradient = CAGradientLayer()
        gradient.frame = CGRectMake(0.0, 0.0, width, height)
        val startColor = UIColor.colorWithRed(12.0 / 255.0, 51.0 / 255.0, 32.0 / 255.0, 1.0).CGColor
        val endColor = UIColor.colorWithRed(4.0 / 255.0, 25.0 / 255.0, 15.0 / 255.0, 1.0).CGColor
        gradient.colors = listOf(startColor, endColor)
        container.layer.addSublayer(gradient)

        // 2. Texture Circles
        val circle1 = UIView(
            frame = CGRectMake(
                width * 0.88 - width * 0.22,
                height * 0.20 - width * 0.22,
                width * 0.44,
                width * 0.44
            )
        ).apply {
            backgroundColor = UIColor.colorWithWhite(1.0, 18.0 / 255.0)
            layer.cornerRadius = width * 0.22
            layer.masksToBounds = true
        }
        container.addSubview(circle1)

        val circle2 = UIView(
            frame = CGRectMake(
                width * 0.84 - width * 0.14,
                height * 0.48 - width * 0.14,
                width * 0.28,
                width * 0.28
            )
        ).apply {
            backgroundColor = UIColor.colorWithWhite(1.0, 18.0 / 255.0)
            layer.cornerRadius = width * 0.14
            layer.masksToBounds = true
        }
        container.addSubview(circle2)

        // 3. Tag: PYLLAR MONEY
        val tagView = UIView(frame = CGRectMake(horizontalPadding, 42.0, 280.0, 56.0))
        tagView.backgroundColor = UIColor.colorWithWhite(1.0, 0.15)
        tagView.layer.cornerRadius = 28.0
        val tagLabel = UILabel(frame = CGRectMake(0.0, 0.0, 280.0, 56.0))
        tagLabel.text = "PYLLAR MONEY"
        tagLabel.textAlignment = platform.UIKit.NSTextAlignmentCenter
        tagLabel.textColor = UIColor.colorWithRed(165.0 / 255.0, 214.0 / 255.0, 167.0 / 255.0, 1.0)
        tagLabel.font = UIFont.boldSystemFontOfSize(26.0)
        tagView.addSubview(tagLabel)
        container.addSubview(tagView)

        // 4. Picture on the right side: Gold & Silver high-res image (matching native Android)
        val goldSilverImage = loadGoldSilverImage()
        if (goldSilverImage != null) {
            val (imgW, imgH) = goldSilverImage.size.useContents { width to height }
            val desiredHeight = 320.0
            val desiredWidth = if (imgH > 0.0) {
                (imgW * desiredHeight) / imgH
            } else {
                desiredHeight
            }
            val imageView = UIImageView(
                frame = CGRectMake(
                    width - horizontalPadding - desiredWidth + 20.0,
                    50.0,
                    desiredWidth,
                    desiredHeight
                )
            ).apply {
                image = goldSilverImage
                contentMode = UIViewContentMode.UIViewContentModeScaleAspectFit
            }
            container.addSubview(imageView)
        }

        // 5. START FROM
        val startFromLabel = UILabel(frame = CGRectMake(horizontalPadding, 160.0, 400.0, 36.0))
        startFromLabel.text = "START FROM"
        startFromLabel.textColor = UIColor.colorWithWhite(1.0, 0.75)
        startFromLabel.font = UIFont.boldSystemFontOfSize(28.0)
        container.addSubview(startFromLabel)

        // 6. ₹101
        val amountLabel = UILabel(frame = CGRectMake(horizontalPadding, 205.0, 290.0, 125.0))
        amountLabel.text = "₹101"
        amountLabel.textColor = UIColor.whiteColor
        amountLabel.font = UIFont.systemFontOfSize(110.0, weight = UIFontWeightHeavy)
        container.addSubview(amountLabel)

        // 7. a day
        val dayLabel = UILabel(frame = CGRectMake(horizontalPadding + 300.0, 268.0, 200.0, 45.0))
        dayLabel.text = "a day"
        dayLabel.textColor = UIColor.colorWithWhite(1.0, 0.85)
        dayLabel.font = UIFont.boldSystemFontOfSize(34.0)
        container.addSubview(dayLabel)

        // 8. • No GST • No lock-in
        val featuresLabel = UILabel(frame = CGRectMake(horizontalPadding, 365.0, 600.0, 36.0))
        featuresLabel.text = "• No GST    • No lock-in"
        featuresLabel.textColor = UIColor.colorWithRed(165.0 / 255.0, 214.0 / 255.0, 167.0 / 255.0, 1.0)
        featuresLabel.font = UIFont.boldSystemFontOfSize(26.0)
        container.addSubview(featuresLabel)

        // 9. SILVER · SAVINGS
        val investLabel = UILabel(frame = CGRectMake(horizontalPadding, 425.0, 600.0, 48.0))
        investLabel.text = "SILVER · SAVINGS"
        investLabel.textColor = UIColor.colorWithRed(255.0 / 255.0, 245.0 / 255.0, 157.0 / 255.0, 1.0)
        investLabel.font = UIFont.boldSystemFontOfSize(40.0)
        container.addSubview(investLabel)

        // 10. ₹20 Lakh+ saved by our members
        val savedLabel = UILabel(frame = CGRectMake(horizontalPadding, 495.0, 600.0, 30.0))
        savedLabel.text = "₹20 Lakh+ saved by our members"
        savedLabel.textColor = UIColor.colorWithWhite(1.0, 0.75)
        savedLabel.font = UIFont.boldSystemFontOfSize(20.0)
        container.addSubview(savedLabel)

        // 11. Divider Line
        val divider = UIView(frame = CGRectMake(horizontalPadding, 545.0, width - horizontalPadding * 2, 2.0))
        divider.backgroundColor = UIColor.colorWithWhite(1.0, 0.15)
        container.addSubview(divider)

        // 12. Footer: AMFI registered · pyllar.in · ARN-341847
        val footerLabel = UILabel(frame = CGRectMake(horizontalPadding, 570.0, 800.0, 36.0))
        footerLabel.text = "AMFI registered · pyllar.in · ARN-341847"
        footerLabel.textColor = UIColor.colorWithWhite(1.0, 0.6)
        footerLabel.font = UIFont.systemFontOfSize(24.0)
        container.addSubview(footerLabel)

        // Render to UIImage
        UIGraphicsBeginImageContextWithOptions(CGSizeMake(width, height), true, 1.0)
        val ctx = UIGraphicsGetCurrentContext()
        if (ctx != null) {
            container.layer.renderInContext(ctx)
        }
        val image = UIGraphicsGetImageFromCurrentImageContext()
        UIGraphicsEndImageContext()
        return image
    }
}
