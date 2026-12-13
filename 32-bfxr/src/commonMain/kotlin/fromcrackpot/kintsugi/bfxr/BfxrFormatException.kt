package fromcrackpot.kintsugi.bfxr

/**
 * The failure of a `.bfxr` document, or of a [BfxrSound]'s values, to meet the format, listing every problem found.
 *
 * @param problems One line per problem, each led by the path of the offending key, such as `params.duration: …`.
 * @param cause The failure behind the problems, such as the JSON parser's, or `null`.
 */
public class BfxrFormatException(
    public val problems: List<String>,
    cause: Throwable? = null,
) : IllegalArgumentException(problems.joinToString(prefix = "Invalid .bfxr sound:\n- ", separator = "\n- "), cause)
