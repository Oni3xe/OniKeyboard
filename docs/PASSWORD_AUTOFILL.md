# Password autofill (feasibility)

Not built. This is the assessment for putting NordPass suggestions in the suggestion strip.

## Proposal

Long-press space would swap EN/FR. The language cell would switch the strip between word suggestions and password suggestions. Password suggestions would be Android inline autofill: `onCreateInlineSuggestionsRequest`, `InlineSuggestionsRequest`, and `onInlineSuggestionsResponse`, with chips from `androidx.autofill` inline UI. API 30 and above.

## Is the platform path sound?

Yes, on API 30+. The platform, not the IME, starts the exchange:

1. The user focuses a field the system considers autofillable (typically a username or password).
2. If the IME declares `android:supportsInlineSuggestions="true"` and the autofill service does too, the system calls `InputMethodService.onCreateInlineSuggestionsRequest()`.
3. The IME returns an `InlineSuggestionsRequest`: how many chips, and an `InlinePresentationSpec` (max size, text size, colours, font) for each.
4. The system asks the autofill service. The service may attach an `InlinePresentation` (a Slice) to each dataset.
5. The system delivers an `InlineSuggestionsResponse`. The IME inflates each chip with `InlineSuggestion.inflate()`. The suggestion text stays inside that view. The IME does not receive the password or the account name.

If either side does not support inline suggestions, Android keeps the older menu above the keyboard. A user toggle cannot ask the system to start this. The toggle can only choose whether to show the chips the system already delivered, instead of word suggestions. The request happens around input start, when the platform decides the field wants autofill.

## NordPass

NordPass documents a normal Android autofill service: enable it in the NordPass app, pick it in system settings, then "suggestions will appear at the top of your keyboard" when a login field is focused. That wording matches the platform menu drawn above the IME, which works even when the IME has no inline support.

NordPass does not document `supportsInlineSuggestions` or `InlinePresentation`. Their release notes describe better app linking and personal-info fill, not IME inline chips. So it is not established that today's NordPass service will fill `onInlineSuggestionsResponse`. If it only returns a classic `FillResponse`, this keyboard would get an empty inline list and NordPass would keep using the menu. That has to be checked on a device: focus a login field with NordPass selected and see whether `onInlineSuggestionsResponse` receives chips.

## Theming

The chip is a Slice the autofill service builds. The IME can pass colours, text size, and a font in `InlinePresentationSpec`, and the service is supposed to follow that spec. It does not use this app's Compose theme, chamfer, or glass. Account names and passwords must not be copied out of the Slice into our own text. Expect a rectangular chip that is only roughly on-palette.

## Privacy

Inline content is private until the user taps a chip. Do not log the response, do not read the Slice text, and do not store it. Word learning and clipboard capture stay off for password fields, as they are now. The IME still must not request `INTERNET`.

## API and effort

API 30+ only. Below that, leave the system menu. Work is the manifest flag, the two `InputMethodService` callbacks, a small host for the inflated views in the strip, and a device pass with NordPass. It does not belong on the key-commit path. Roughly a focused change in the IME service and the suggestion strip, plus a manual NordPass check, not a new password database.

## Long-press space

Not built. Space is committed on key-down, with no wait. A long-press that swaps language without also inserting a space has to delay that commit until the press is known to be short. That delay would land on every normal space. Committing immediately and swapping language on a long-press would insert a space and change language together. Neither keeps a normal space instant and a long-press free of a space.
