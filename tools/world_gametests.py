"""Regenerates the two loader classes that declare the WorldGameTests, from its public static
methods. A test that needs more annotation arguments gets a comment in WorldGameTests:

    // gametest: <name> timeoutTicks = 200, batch = "x"

    python tools/world_gametests.py
"""
import re, sys
import os
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
src = open(root + '/common/src/main/java/com/magicboom/gametest/WorldGameTests.java', encoding='utf-8').read()
names = re.findall(r'public static void (\w+)\(GameTestHelper helper\)', src)
# Tests that need a longer timeout or their own batch: name -> extra annotation args
extra = {}
for m in re.finditer(r'// gametest: (\w+) (.*)', src):
    extra[m.group(1)] = m.group(2).strip()

def body(prefix, template, static):
    out = []
    for n in names:
        args = 'template = TEMPLATE' + ((', ' + extra[n]) if n in extra else '')
        out.append(f'    @GameTest({args})\n    public {"static " if static else ""}void {n}(GameTestHelper helper) {{\n        WorldGameTests.{n}(helper);\n    }}\n')
    return '\n'.join(out)

fabric = f'''package com.magicboom.fabric.gametest;

import com.magicboom.gametest.WorldGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the world milestone's GameTests for Fabric (the {{@code fabric-gametest}} entrypoint),
 * on the {{@code magicboom:world_test}} template. Generated from {{@link WorldGameTests}}; keep the
 * two in step.
 */
public final class WorldFabricGameTests {{
    private static final String TEMPLATE = "magicboom:world_test";

{body('', '', False)}}}
'''
neo = f'''package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.WorldGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the world milestone's GameTests for NeoForge, on the {{@code magicboom:world_test}}
 * template (see {{@link MagicBoomNeoForgeGameTests}} for how the name resolves). Generated from
 * {{@link WorldGameTests}}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldNeoForgeGameTests {{
    private static final String TEMPLATE = "world_test";

{body('', '', True)}}}
'''
open(root + '/fabric/src/main/java/com/magicboom/fabric/gametest/WorldFabricGameTests.java', 'w', encoding='utf-8', newline='\n').write(fabric)
open(root + '/neoforge/src/main/java/com/magicboom/neoforge/gametest/WorldNeoForgeGameTests.java', 'w', encoding='utf-8', newline='\n').write(neo)
print(len(names), 'tests')
