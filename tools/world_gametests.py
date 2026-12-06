"""Regenerates the loader classes that declare the WorldGameTests, ArcanumGameTests,
IgnisGameTests, SchoolGameTests, and TerraGameTests, from their public static methods. A test that needs more annotation arguments gets
a comment in its class:

    // gametest: <name> timeoutTicks = 200, batch = "x"

    python tools/world_gametests.py
"""
import re
import os
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")

# Each shared test class: its name, the milestone it covers, its template on Fabric and on
# NeoForge (NeoForge adds the mod namespace itself), and a few words on the template.
SUITES = [
    ('World', "the world milestone's", 'magicboom:world_test', 'world_test', '{@code magicboom:world_test}'),
    ('Arcanum', "the Arcanum spells'", 'magicboom:empty', 'empty', '{@code magicboom:empty}'),
    ('Ignis', "the Ignis spells'", 'magicboom:empty', 'empty', '{@code magicboom:empty}'),
    ('School', "the Arcanum school's", 'magicboom:empty', 'empty', '{@code magicboom:empty}'),
    ('Terra', "the Terra school's", 'magicboom:empty', 'empty', '{@code magicboom:empty}'),
    ('Aer', "the Aer school's", 'magicboom:empty', 'empty', '{@code magicboom:empty}'),
    ('Lumen', "the Lumen school's", 'magicboom:empty', 'empty', '{@code magicboom:empty}'),
    ('Umbra', "the Umbra school's", 'magicboom:empty', 'empty', '{@code magicboom:empty}'),
    ('Forbidden', "the forbidden magic's", 'magicboom:empty', 'empty', '{@code magicboom:empty}'),
]


def body(cls, names, extra, static):
    out = []
    for n in names:
        args = 'template = TEMPLATE' + ((', ' + extra[n]) if n in extra else '')
        out.append(f'    @GameTest({args})\n    public {"static " if static else ""}void {n}(GameTestHelper helper) {{\n        {cls}.{n}(helper);\n    }}\n')
    return '\n'.join(out)


for prefix, what, fabric_template, neo_template, template_doc in SUITES:
    cls = prefix + 'GameTests'
    src = open(root + f'/common/src/main/java/com/magicboom/gametest/{cls}.java', encoding='utf-8').read()
    names = re.findall(r'public static void (\w+)\(GameTestHelper helper\)', src)
    # Tests that need a longer timeout or their own batch: name -> extra annotation args
    extra = {}
    for m in re.finditer(r'// gametest: (\w+) (.*)', src):
        extra[m.group(1)] = m.group(2).strip()

    fabric = f'''package com.magicboom.fabric.gametest;

import com.magicboom.gametest.{cls};
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares {what} GameTests for Fabric (the {{@code fabric-gametest}} entrypoint),
 * on the {template_doc} template. Generated from {{@link {cls}}}; keep the
 * two in step.
 */
public final class {prefix}FabricGameTests {{
    private static final String TEMPLATE = "{fabric_template}";

{body(cls, names, extra, False)}}}
'''
    neo = f'''package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.{cls};
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares {what} GameTests for NeoForge, on the {template_doc}
 * template (see {{@link MagicBoomNeoForgeGameTests}} for how the name resolves). Generated from
 * {{@link {cls}}}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class {prefix}NeoForgeGameTests {{
    private static final String TEMPLATE = "{neo_template}";

{body(cls, names, extra, True)}}}
'''
    open(root + f'/fabric/src/main/java/com/magicboom/fabric/gametest/{prefix}FabricGameTests.java', 'w', encoding='utf-8', newline='\n').write(fabric)
    open(root + f'/neoforge/src/main/java/com/magicboom/neoforge/gametest/{prefix}NeoForgeGameTests.java', 'w', encoding='utf-8', newline='\n').write(neo)
    print(cls, len(names), 'tests')
