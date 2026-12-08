# ReelGuard Pro (Google Play subscription)

Blocking at the daily limit needs Pro. Counting, history, the widget and warnings are free. Installs that had finished
setup before the first version with Pro keep blocking for free (stored on the device, so a reinstall loses it).

Google Play Billing is the only payment method. There is no account and no server.

## Play Console setup

Needs a payments (merchant) profile, which only the account holder can create, and a build containing the billing library
uploaded to a testing track. Check Google's current steps; the Console changes.

Create **one subscription** with **two base plans**. The ids must match the app (`billing/ProPlans.kt`):

| Item | Id | Billing period | Type | India | United States |
| --- | --- | --- | --- | --- | --- |
| Subscription | `reelguard_pro` | | | | |
| Base plan | `monthly` | 1 month | Auto-renewing | ₹15 | US$1 |
| Base plan | `yearly` | 1 year | Auto-renewing | ₹120 | US$8 |

Other countries: let the Console convert from the US price, then review. Activate both base plans. Prices live only in the
Console; the app shows whatever Google Play returns. The app ignores offers (trials, discounts): only base plans are sold.

## Testing

1. Use the **internal testing** track. Do not add closed-test testers to it: that can remove them from the closed test.
2. Add your tester account under license testing, so it is not charged. Test subscriptions renew every few minutes.
3. Check: buy each plan; cancel and wait for expiry (blocking turns off); restore after reinstall; a pending payment
   ("slow test card"); no network; the sideloaded APK shows "Plans are not available".

An upload uses up its `versionCode`, so later releases need a higher one.

## Before releasing

- [ ] Publish the updated privacy policy (`PRIVACY.md` and `site/privacy.html`).
- [ ] Store listing: say blocking needs a paid subscription, and change "free and open source".
- [ ] Website (`site/index.html`): remove "Free" claims and the price of 0 in the structured data.
- [ ] Play Console: content questionnaire, "contains in-app purchases", and Data safety. The app sends no purchase data
      itself; if the Firebase project is linked to Google Play, Analytics records purchase events, so declare them.
- [ ] Accessibility declaration and demo video: blocking now needs Pro, so reviewers need a way to see it.

## Known limits

- The subscription is checked on the device only. The code is public (MIT), so anyone can build a copy with Pro unlocked.
- If Google Play cannot be reached, the last known state is kept.
- Play purchases are not expected to work in the APK downloaded from GitHub.
