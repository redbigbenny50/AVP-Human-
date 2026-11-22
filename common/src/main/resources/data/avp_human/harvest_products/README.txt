HARVEST PRODUCTS - what a mob gives when it is brushed, sheared, milked or bowl-fed.

Any data pack, mod or KubeJS script can add files in data/<namespace>/harvest_products/<name>.json. A file always
beats the defaults, and listing a product also makes the mob DONATE it: drawing from it with a syringe takes the
tool's gene and a product gene, so whatever it is injected into gives the same thing - even a modded mob with no gene
data of its own. Undead, constructs, spirits and bosses never carry or receive harvest genes.

Example - a modded yeti that sheds fur:

{
  "entity": "somemod:yeti",
  "shear": { "item": "somemod:yeti_fur", "count": [1, 3] },
  "brush": { "item": "minecraft:snowball" }
}

  entity  one mob ("somemod:yeti"), a list (["somemod:yeti", "somemod:snow_ox"]) or a mob tag ("#somemod:furry")
  shear / brush / milk / bowl
          { "item": "<item id or #item tag>", "count": 2 or [min, max] }  - a tag gives its first item
          "none"        - this mob does not give anything for that tool, whatever the defaults say
          "suspicious"  - (bowl only) a suspicious stew with a random effect
  require  (optional) mob tags the mob must ALSO be in, e.g. ["#avp_alien:royal_aliens"] - only royal ones
  priority (optional, default 0) when two files cover the same mob and tool, the higher priority wins; equal
           priorities go by file name

Defaults, for mobs no file mentions:
  shears  wool from #avp_human:harvest/fluffy (sheep, llamas, goats ...), leather from everything else
          (hides, skin, players and humanoids). Add a modded mob to that tag to make it give wool.
  bowl    mushroom stew from passive animals, a random suspicious stew from anything else
  brush   nothing - brushing comes from files (the armadillo's scutes ship as one)
  bucket  the mob's substance genes (milk, slime, honey, ink), plus any "milk" product a file gives it
