package raven.compose.ui.text.input

import raven.cinterop.RReturnKey
import raven.cinterop.RTextInputType
import raven.cinterop.R_RETURN_KEY_DEFAULT
import raven.cinterop.R_RETURN_KEY_DONE
import raven.cinterop.R_RETURN_KEY_GO
import raven.cinterop.R_RETURN_KEY_NEXT
import raven.cinterop.R_RETURN_KEY_SEARCH
import raven.cinterop.R_RETURN_KEY_SEND
import raven.cinterop.R_TEXT_INPUT_TYPE_DECIMAL
import raven.cinterop.R_TEXT_INPUT_TYPE_EMAIL
import raven.cinterop.R_TEXT_INPUT_TYPE_NUMBER
import raven.cinterop.R_TEXT_INPUT_TYPE_PHONE
import raven.cinterop.R_TEXT_INPUT_TYPE_TEXT
import raven.cinterop.R_TEXT_INPUT_TYPE_URL
import raven.compose.ui.InternalComposeRavenApi

// Compose's IME options, over Raven's input type and return key (spec section 6, Text). They
// choose the on-screen keyboard where there is one; on a desktop only Enter's action and a
// password field show.

/** What a field holds, as Compose's: Raven's input type, and a password field for the passwords. */
public enum class KeyboardType(@property:InternalComposeRavenApi public val raven: RTextInputType, internal val isPassword: Boolean = false) {
    Unspecified(R_TEXT_INPUT_TYPE_TEXT),
    Text(R_TEXT_INPUT_TYPE_TEXT),
    Ascii(R_TEXT_INPUT_TYPE_TEXT),
    Number(R_TEXT_INPUT_TYPE_NUMBER),
    Phone(R_TEXT_INPUT_TYPE_PHONE),
    Uri(R_TEXT_INPUT_TYPE_URL),
    Email(R_TEXT_INPUT_TYPE_EMAIL),
    Password(R_TEXT_INPUT_TYPE_TEXT, isPassword = true),
    NumberPassword(R_TEXT_INPUT_TYPE_NUMBER, isPassword = true),
    Decimal(R_TEXT_INPUT_TYPE_DECIMAL),
    ;

    /** Whether a field of this type hides its text. */
    @InternalComposeRavenApi
    public val hidesText: Boolean get() = isPassword
}

/** What Enter does in a field, as Compose's: Raven's return key, and which `KeyboardActions` callback runs. */
public enum class ImeAction(@property:InternalComposeRavenApi public val raven: RReturnKey) {
    Unspecified(R_RETURN_KEY_DEFAULT),
    Default(R_RETURN_KEY_DEFAULT),
    None(R_RETURN_KEY_DEFAULT),
    Go(R_RETURN_KEY_GO),
    Search(R_RETURN_KEY_SEARCH),
    Send(R_RETURN_KEY_SEND),
    Previous(R_RETURN_KEY_NEXT),
    Next(R_RETURN_KEY_NEXT),
    Done(R_RETURN_KEY_DONE),
}

/**
 * Whether the on-screen keyboard starts words or sentences with a capital, as Compose's. Raven has
 * no such setting (a desktop keyboard has none), so it is taken and ignored (section 12).
 */
public enum class KeyboardCapitalization { Unspecified, None, Characters, Words, Sentences }
