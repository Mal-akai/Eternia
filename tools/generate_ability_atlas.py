from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import json, math, re
root=Path("src/main/resources/assets/eternia/textures/gui")
root.mkdir(parents=True,exist_ok=True)
entries=json.loads("[[\"dash\",\"arrow\",\"amber\"],[\"ground_slam\",\"crack\",\"amber\"],[\"iron_skin\",\"shield\",\"earth\"],[\"ember_dart\",\"flame\",\"fire\"],[\"frost_guard\",\"shield\",\"ice\"],[\"tao_pulse\",\"rings\",\"tao\"],[\"second_wind\",\"hearts\",\"tao\"],[\"technique_driving_blow\",\"fist\",\"amber\"],[\"technique_shoulder_drive\",\"shoulder\",\"amber\"],[\"technique_sweeping_step\",\"crescent\",\"amber\"],[\"technique_falling_form\",\"down\",\"amber\"],[\"technique_measured_feint\",\"eye\",\"amber\"],[\"spell_flowbind\",\"wave\",\"water\"],[\"spell_shard_rise\",\"crystal\",\"earth\"],[\"spell_wind_shear\",\"wind\",\"wind\"],[\"spell_rime_pin\",\"snow\",\"ice\"],[\"spell_arc_needle\",\"bolt\",\"electric\"],[\"spell_bitter_dart\",\"thorn\",\"jade\"],[\"spell_shadow_press\",\"moon\",\"dark\"],[\"spell_dawn_mend\",\"cross\",\"light\"],[\"technique_backstep\",\"back\",\"amber\"],[\"technique_edge_alignment\",\"blade\",\"amber\"],[\"technique_low_sweep\",\"crescent\",\"amber\"],[\"spell_current_step\",\"wave\",\"water\"],[\"spell_stone_brace\",\"stone\",\"earth\"],[\"spell_soft_landing\",\"feather\",\"wind\"],[\"spell_antidote_veil\",\"vial\",\"jade\"],[\"spell_quench\",\"droplet\",\"water\"],[\"spell_lumen_mark\",\"star\",\"light\"],[\"PUSH\",\"arrow\",\"gold\"],[\"PULL\",\"pull\",\"gold\"],[\"LIFT\",\"up\",\"gold\"],[\"SEVER\",\"blade\",\"gold\"],[\"HASTEN\",\"double\",\"gold\"],[\"GATHER\",\"cluster\",\"gold\"],[\"BIND\",\"chain\",\"gold\"],[\"GUARD\",\"shield\",\"gold\"],[\"GROW\",\"sprout\",\"gold\"],[\"ENDURE\",\"stone\",\"gold\"],[\"MEND\",\"cross\",\"gold\"],[\"PURIFY\",\"droplet\",\"gold\"],[\"KINDLE\",\"flame\",\"gold\"],[\"FREEZE\",\"snow\",\"gold\"],[\"SLOW\",\"hourglass\",\"gold\"],[\"REFLECT\",\"mirror\",\"gold\"],[\"REVEAL\",\"eye\",\"gold\"],[\"HIDE\",\"moon\",\"gold\"],[\"RESONATE\",\"rings\",\"gold\"],[\"WEAKEN\",\"crack\",\"gold\"],[\"GUIDE\",\"star\",\"gold\"],[\"RELEASE\",\"open\",\"gold\"],[\"SEAL\",\"lock\",\"gold\"],[\"SENSE\",\"radar\",\"gold\"],[\"ECHO\",\"echo\",\"gold\"],[\"HEAT\",\"sun\",\"gold\"],[\"COOL\",\"feather\",\"gold\"],[\"SHAPE\",\"cube\",\"gold\"],[\"SHRINK\",\"inward\",\"gold\"],[\"ABSORB\",\"inward\",\"tao\"],[\"EMIT\",\"outward\",\"gold\"],[\"DISPERSE\",\"scatter\",\"gold\"],[\"CORRODE\",\"vial\",\"gold\"],[\"SPLIT\",\"split\",\"gold\"],[\"MARK\",\"target\",\"gold\"],[\"DISRUPT\",\"bolt\",\"gold\"],[\"SILENCE\",\"mute\",\"gold\"],[\"WARD\",\"shield\",\"light\"],[\"TEMPER\",\"anvil\",\"gold\"],[\"FORTIFY\",\"wall\",\"gold\"],[\"RESTORE\",\"hearts\",\"gold\"],[\"tao_sight\",\"eye\",\"tao\"],[\"tao_enhancement\",\"bolt\",\"tao\"],[\"tao_armor\",\"shield\",\"tao\"],[\"tao_imbuement\",\"blade\",\"tao\"],[\"tao_emission\",\"outward\",\"tao\"],[\"tao_pressure\",\"rings\",\"tao\"],[\"tao_suppression\",\"moon\",\"tao\"],[\"soul_sanctum\",\"lock\",\"tao\"],[\"universal_braced_guard\",\"shield\",\"amber\"],[\"universal_lunge\",\"arrow\",\"amber\"],[\"universal_palm_strike\",\"blade\",\"amber\"],[\"universal_leg_hook\",\"star\",\"amber\"],[\"universal_broad_sweep\",\"blade\",\"amber\"],[\"universal_backstep\",\"arrow\",\"amber\"],[\"universal_quickfoot\",\"star\",\"amber\"],[\"universal_leaping_step\",\"arrow\",\"amber\"],[\"universal_stone_breath\",\"wave\",\"amber\"],[\"universal_patient_hands\",\"anvil\",\"amber\"],[\"universal_enduring_stride\",\"arrow\",\"amber\"],[\"universal_shield_advance\",\"shield\",\"amber\"],[\"universal_measured_counter\",\"star\",\"amber\"],[\"universal_hammer_palm\",\"fist\",\"amber\"],[\"universal_soft_landing\",\"star\",\"amber\"],[\"universal_heat_sense\",\"eye\",\"light\"],[\"universal_danger_sense\",\"eye\",\"light\"],[\"universal_echo_sense\",\"eye\",\"light\"],[\"universal_night_sense\",\"eye\",\"light\"],[\"universal_residue_sense\",\"eye\",\"light\"],[\"gift_push_0\",\"outward\",\"wind\"],[\"gift_push_1\",\"arrow\",\"wind\"],[\"gift_push_2\",\"crack\",\"wind\"],[\"gift_pull_0\",\"inward\",\"wind\"],[\"gift_pull_1\",\"inward\",\"wind\"],[\"gift_pull_2\",\"pull\",\"wind\"],[\"gift_lift_0\",\"feather\",\"wind\"],[\"gift_lift_1\",\"feather\",\"wind\"],[\"gift_lift_2\",\"shield\",\"wind\"],[\"gift_sever_0\",\"blade\",\"amber\"],[\"gift_sever_1\",\"blade\",\"amber\"],[\"gift_sever_2\",\"blade\",\"amber\"],[\"gift_hasten_0\",\"arrow\",\"amber\"],[\"gift_hasten_1\",\"arrow\",\"amber\"],[\"gift_hasten_2\",\"double\",\"amber\"],[\"gift_gather_0\",\"cluster\",\"wind\"],[\"gift_gather_1\",\"inward\",\"wind\"],[\"gift_gather_2\",\"inward\",\"wind\"],[\"gift_bind_0\",\"chain\",\"earth\"],[\"gift_bind_1\",\"chain\",\"earth\"],[\"gift_bind_2\",\"chain\",\"earth\"],[\"gift_guard_0\",\"shield\",\"earth\"],[\"gift_guard_1\",\"shield\",\"earth\"],[\"gift_guard_2\",\"shield\",\"earth\"],[\"gift_grow_0\",\"hearts\",\"earth\"],[\"gift_grow_1\",\"sprout\",\"earth\"],[\"gift_grow_2\",\"sprout\",\"earth\"],[\"gift_endure_0\",\"stone\",\"amber\"],[\"gift_endure_1\",\"stone\",\"amber\"],[\"gift_endure_2\",\"stone\",\"amber\"],[\"gift_mend_0\",\"cross\",\"water\"],[\"gift_mend_1\",\"hearts\",\"water\"],[\"gift_mend_2\",\"hearts\",\"water\"],[\"gift_purify_0\",\"droplet\",\"water\"],[\"gift_purify_1\",\"droplet\",\"water\"],[\"gift_purify_2\",\"droplet\",\"water\"],[\"gift_kindle_0\",\"flame\",\"fire\"],[\"gift_kindle_1\",\"flame\",\"fire\"],[\"gift_kindle_2\",\"flame\",\"fire\"],[\"gift_freeze_0\",\"snow\",\"ice\"],[\"gift_freeze_1\",\"shield\",\"ice\"],[\"gift_freeze_2\",\"snow\",\"ice\"],[\"gift_slow_0\",\"hourglass\",\"ice\"],[\"gift_slow_1\",\"hourglass\",\"ice\"],[\"gift_slow_2\",\"hourglass\",\"ice\"],[\"gift_reflect_0\",\"mirror\",\"light\"],[\"gift_reflect_1\",\"mirror\",\"light\"],[\"gift_reflect_2\",\"mirror\",\"light\"],[\"gift_reveal_0\",\"eye\",\"light\"],[\"gift_reveal_1\",\"eye\",\"light\"],[\"gift_reveal_2\",\"eye\",\"light\"],[\"gift_hide_0\",\"moon\",\"light\"],[\"gift_hide_1\",\"arrow\",\"light\"],[\"gift_hide_2\",\"moon\",\"light\"],[\"gift_resonate_0\",\"rings\",\"electric\"],[\"gift_resonate_1\",\"rings\",\"electric\"],[\"gift_resonate_2\",\"crack\",\"electric\"],[\"gift_weaken_0\",\"crack\",\"water\"],[\"gift_weaken_1\",\"crack\",\"water\"],[\"gift_weaken_2\",\"crack\",\"water\"],[\"gift_guide_0\",\"target\",\"wind\"],[\"gift_guide_1\",\"star\",\"wind\"],[\"gift_guide_2\",\"star\",\"wind\"],[\"gift_release_0\",\"crack\",\"amber\"],[\"gift_release_1\",\"open\",\"amber\"],[\"gift_release_2\",\"open\",\"amber\"],[\"gift_seal_0\",\"chain\",\"earth\"],[\"gift_seal_1\",\"chain\",\"earth\"],[\"gift_seal_2\",\"chain\",\"earth\"],[\"gift_sense_0\",\"eye\",\"light\"],[\"gift_sense_1\",\"eye\",\"light\"],[\"gift_sense_2\",\"eye\",\"light\"],[\"gift_echo_0\",\"blade\",\"electric\"],[\"gift_echo_1\",\"rings\",\"electric\"],[\"gift_echo_2\",\"rings\",\"electric\"],[\"gift_heat_0\",\"flame\",\"fire\"],[\"gift_heat_1\",\"flame\",\"fire\"],[\"gift_heat_2\",\"target\",\"fire\"],[\"gift_cool_0\",\"snow\",\"ice\"],[\"gift_cool_1\",\"feather\",\"ice\"],[\"gift_cool_2\",\"snow\",\"ice\"],[\"gift_shape_0\",\"fist\",\"earth\"],[\"gift_shape_1\",\"fist\",\"earth\"],[\"gift_shape_2\",\"cube\",\"earth\"],[\"gift_shrink_0\",\"inward\",\"wind\"],[\"gift_shrink_1\",\"inward\",\"wind\"],[\"gift_shrink_2\",\"inward\",\"wind\"],[\"gift_absorb_0\",\"inward\",\"water\"],[\"gift_absorb_1\",\"flame\",\"water\"],[\"gift_absorb_2\",\"inward\",\"water\"],[\"gift_emit_0\",\"outward\",\"light\"],[\"gift_emit_1\",\"target\",\"light\"],[\"gift_emit_2\",\"outward\",\"light\"],[\"gift_disperse_0\",\"scatter\",\"wind\"],[\"gift_disperse_1\",\"scatter\",\"wind\"],[\"gift_disperse_2\",\"droplet\",\"wind\"],[\"gift_corrode_0\",\"vial\",\"water\"],[\"gift_corrode_1\",\"vial\",\"water\"],[\"gift_corrode_2\",\"vial\",\"water\"],[\"gift_split_0\",\"blade\",\"amber\"],[\"gift_split_1\",\"crack\",\"amber\"],[\"gift_split_2\",\"split\",\"amber\"],[\"gift_mark_0\",\"target\",\"light\"],[\"gift_mark_1\",\"target\",\"light\"],[\"gift_mark_2\",\"target\",\"light\"],[\"gift_disrupt_0\",\"bolt\",\"electric\"],[\"gift_disrupt_1\",\"rings\",\"electric\"],[\"gift_disrupt_2\",\"crack\",\"electric\"],[\"gift_silence_0\",\"moon\",\"electric\"],[\"gift_silence_1\",\"moon\",\"electric\"],[\"gift_silence_2\",\"mute\",\"electric\"],[\"gift_ward_0\",\"shield\",\"light\"],[\"gift_ward_1\",\"shield\",\"light\"],[\"gift_ward_2\",\"shield\",\"light\"],[\"gift_temper_0\",\"fist\",\"amber\"],[\"gift_temper_1\",\"blade\",\"amber\"],[\"gift_temper_2\",\"flame\",\"amber\"],[\"gift_fortify_0\",\"wall\",\"amber\"],[\"gift_fortify_1\",\"wall\",\"amber\"],[\"gift_fortify_2\",\"shield\",\"amber\"],[\"gift_restore_0\",\"hearts\",\"water\"],[\"gift_restore_1\",\"hearts\",\"water\"],[\"gift_restore_2\",\"hearts\",\"water\"],[\"BREATHE\",\"wave\",\"gold\"],[\"gift_breathe_0\",\"wave\",\"water\"],[\"gift_breathe_1\",\"hearts\",\"water\"],[\"gift_breathe_2\",\"rings\",\"water\"],[\"SHELTER\",\"shield\",\"gold\"],[\"gift_shelter_0\",\"shield\",\"amber\"],[\"gift_shelter_1\",\"shield\",\"amber\"],[\"gift_shelter_2\",\"shield\",\"amber\"],[\"PROPEL\",\"star\",\"gold\"],[\"gift_propel_0\",\"arrow\",\"amber\"],[\"gift_propel_1\",\"outward\",\"amber\"],[\"gift_propel_2\",\"arrow\",\"amber\"],[\"UNCOVER\",\"eye\",\"gold\"],[\"gift_uncover_0\",\"eye\",\"light\"],[\"gift_uncover_1\",\"eye\",\"light\"],[\"gift_uncover_2\",\"moon\",\"light\"],[\"STILL\",\"star\",\"gold\"],[\"gift_still_0\",\"arrow\",\"ice\"],[\"gift_still_1\",\"star\",\"ice\"],[\"gift_still_2\",\"star\",\"ice\"],[\"BALANCE\",\"star\",\"gold\"],[\"gift_balance_0\",\"fist\",\"amber\"],[\"gift_balance_1\",\"star\",\"amber\"],[\"gift_balance_2\",\"blade\",\"amber\"],[\"CUSHION\",\"star\",\"gold\"],[\"gift_cushion_0\",\"feather\",\"amber\"],[\"gift_cushion_1\",\"star\",\"amber\"],[\"gift_cushion_2\",\"shield\",\"amber\"],[\"FOCUS\",\"star\",\"gold\"],[\"gift_focus_0\",\"eye\",\"light\"],[\"gift_focus_1\",\"target\",\"light\"],[\"gift_focus_2\",\"target\",\"light\"],[\"NOURISH\",\"hearts\",\"gold\"],[\"gift_nourish_0\",\"hearts\",\"earth\"],[\"gift_nourish_1\",\"hearts\",\"earth\"],[\"gift_nourish_2\",\"hearts\",\"earth\"],[\"DISSOLVE\",\"crack\",\"gold\"],[\"gift_dissolve_0\",\"droplet\",\"water\"],[\"gift_dissolve_1\",\"droplet\",\"water\"],[\"gift_dissolve_2\",\"crack\",\"water\"],[\"PIVOT\",\"arrow\",\"gold\"],[\"gift_pivot_0\",\"arrow\",\"amber\"],[\"gift_pivot_1\",\"arrow\",\"amber\"],[\"gift_pivot_2\",\"arrow\",\"amber\"],[\"EXHALE\",\"outward\",\"gold\"],[\"gift_exhale_0\",\"outward\",\"amber\"],[\"gift_exhale_1\",\"outward\",\"amber\"],[\"gift_exhale_2\",\"outward\",\"amber\"],[\"INSULATE\",\"shield\",\"gold\"],[\"gift_insulate_0\",\"snow\",\"amber\"],[\"gift_insulate_1\",\"shield\",\"amber\"],[\"gift_insulate_2\",\"shield\",\"amber\"],[\"LURE\",\"inward\",\"gold\"],[\"gift_lure_0\",\"rings\",\"electric\"],[\"gift_lure_1\",\"inward\",\"electric\"],[\"gift_lure_2\",\"inward\",\"electric\"],[\"REPEL\",\"star\",\"gold\"],[\"gift_repel_0\",\"outward\",\"amber\"],[\"gift_repel_1\",\"shield\",\"amber\"],[\"gift_repel_2\",\"star\",\"amber\"],[\"ability_veilwalker_fade\",\"moon\",\"light\"],[\"ability_veilwalker_shared_veil\",\"moon\",\"light\"],[\"ability_veilwalker_lost_trail\",\"moon\",\"light\"],[\"ability_veilwalker_silent_passage\",\"arrow\",\"light\"],[\"ability_harmonic_bond_steady_note\",\"rings\",\"electric\"],[\"ability_harmonic_bond_shared_rhythm\",\"rings\",\"electric\"],[\"ability_harmonic_bond_harmonic_recovery\",\"hearts\",\"electric\"],[\"ability_fracture_frequency_vibrating_palm\",\"fist\",\"electric\"],[\"ability_fracture_frequency_material_shock\",\"rings\",\"electric\"],[\"ability_fracture_frequency_crescendo_break\",\"rings\",\"electric\"],[\"ability_resonant_aegis_damping_shell\",\"shield\",\"electric\"],[\"ability_resonant_aegis_interference_ring\",\"rings\",\"electric\"],[\"ability_resonant_aegis_harmonic_guard\",\"shield\",\"electric\"],[\"ability_oracle_lens_life_scan\",\"eye\",\"light\"],[\"ability_oracle_lens_focus_read\",\"eye\",\"light\"],[\"ability_oracle_lens_dark_perception\",\"eye\",\"light\"],[\"ability_vital_siphon_siphoning_touch\",\"inward\",\"water\"],[\"ability_vital_siphon_absorption_shell\",\"shield\",\"water\"],[\"ability_vital_siphon_feeding_wave\",\"wave\",\"water\"],[\"ability_renewal_art_minor_renewal\",\"hearts\",\"water\"],[\"ability_renewal_art_renewing_aura\",\"hearts\",\"water\"],[\"ability_renewal_art_cleansing_bloom\",\"hearts\",\"water\"],[\"ability_bulwark_keeper_hold_line\",\"chain\",\"amber\"],[\"ability_bulwark_keeper_guard_circle\",\"shield\",\"amber\"],[\"ability_bulwark_keeper_stand_firm\",\"shield\",\"amber\"],[\"ability_motion_adept_quickening\",\"arrow\",\"amber\"],[\"ability_motion_adept_flash_step\",\"arrow\",\"amber\"],[\"ability_motion_adept_overclock\",\"chain\",\"amber\"],[\"ability_mirror_weaver_mirror_shell\",\"shield\",\"light\"],[\"ability_mirror_weaver_rebounding_pulse\",\"rings\",\"light\"],[\"ability_mirror_weaver_counterflash\",\"mirror\",\"light\"],[\"ability_collector_collect\",\"inward\",\"wind\"],[\"ability_collector_reel_in\",\"inward\",\"wind\"],[\"ability_collector_convergence\",\"inward\",\"wind\"],[\"ability_living_form_reinforced_form\",\"fist\",\"earth\"],[\"ability_living_form_agile_form\",\"fist\",\"earth\"],[\"ability_living_form_power_form\",\"fist\",\"earth\"]]")
markers={"gift_push_0":1,"gift_push_1":2,"gift_push_2":3,"gift_pull_0":1,"gift_pull_1":2,"gift_pull_2":3,"gift_lift_0":1,"gift_lift_1":2,"gift_lift_2":3,"gift_sever_0":1,"gift_sever_1":2,"gift_sever_2":3,"gift_hasten_0":1,"gift_hasten_1":2,"gift_hasten_2":3,"gift_gather_0":1,"gift_gather_1":2,"gift_gather_2":3,"gift_bind_0":1,"gift_bind_1":2,"gift_bind_2":3,"gift_guard_0":1,"gift_guard_1":2,"gift_guard_2":3,"gift_grow_0":1,"gift_grow_1":2,"gift_grow_2":3,"gift_endure_0":1,"gift_endure_1":2,"gift_endure_2":3,"gift_mend_0":1,"gift_mend_1":2,"gift_mend_2":3,"gift_purify_0":1,"gift_purify_1":2,"gift_purify_2":3,"gift_kindle_0":1,"gift_kindle_1":2,"gift_kindle_2":3,"gift_freeze_0":1,"gift_freeze_1":2,"gift_freeze_2":3,"gift_slow_0":1,"gift_slow_1":2,"gift_slow_2":3,"gift_reflect_0":1,"gift_reflect_1":2,"gift_reflect_2":3,"gift_reveal_0":1,"gift_reveal_1":2,"gift_reveal_2":3,"gift_hide_0":1,"gift_hide_1":2,"gift_hide_2":3,"gift_resonate_0":1,"gift_resonate_1":2,"gift_resonate_2":3,"gift_weaken_0":1,"gift_weaken_1":2,"gift_weaken_2":3,"gift_guide_0":1,"gift_guide_1":2,"gift_guide_2":3,"gift_release_0":1,"gift_release_1":2,"gift_release_2":3,"gift_seal_0":1,"gift_seal_1":2,"gift_seal_2":3,"gift_sense_0":1,"gift_sense_1":2,"gift_sense_2":3,"gift_echo_0":1,"gift_echo_1":2,"gift_echo_2":3,"gift_heat_0":1,"gift_heat_1":2,"gift_heat_2":3,"gift_cool_0":1,"gift_cool_1":2,"gift_cool_2":3,"gift_shape_0":1,"gift_shape_1":2,"gift_shape_2":3,"gift_shrink_0":1,"gift_shrink_1":2,"gift_shrink_2":3,"gift_absorb_0":1,"gift_absorb_1":2,"gift_absorb_2":3,"gift_emit_0":1,"gift_emit_1":2,"gift_emit_2":3,"gift_disperse_0":1,"gift_disperse_1":2,"gift_disperse_2":3,"gift_corrode_0":1,"gift_corrode_1":2,"gift_corrode_2":3,"gift_split_0":1,"gift_split_1":2,"gift_split_2":3,"gift_mark_0":1,"gift_mark_1":2,"gift_mark_2":3,"gift_disrupt_0":1,"gift_disrupt_1":2,"gift_disrupt_2":3,"gift_silence_0":1,"gift_silence_1":2,"gift_silence_2":3,"gift_ward_0":1,"gift_ward_1":2,"gift_ward_2":3,"gift_temper_0":1,"gift_temper_1":2,"gift_temper_2":3,"gift_fortify_0":1,"gift_fortify_1":2,"gift_fortify_2":3,"gift_restore_0":1,"gift_restore_1":2,"gift_restore_2":3,"gift_breathe_0":1,"gift_breathe_1":2,"gift_breathe_2":3,"gift_shelter_0":1,"gift_shelter_1":2,"gift_shelter_2":3,"gift_propel_0":1,"gift_propel_1":2,"gift_propel_2":3,"gift_uncover_0":1,"gift_uncover_1":2,"gift_uncover_2":3,"gift_still_0":1,"gift_still_1":2,"gift_still_2":3,"gift_balance_0":1,"gift_balance_1":2,"gift_balance_2":3,"gift_cushion_0":1,"gift_cushion_1":2,"gift_cushion_2":3,"gift_focus_0":1,"gift_focus_1":2,"gift_focus_2":3,"gift_nourish_0":1,"gift_nourish_1":2,"gift_nourish_2":3,"gift_dissolve_0":1,"gift_dissolve_1":2,"gift_dissolve_2":3,"gift_pivot_0":1,"gift_pivot_1":2,"gift_pivot_2":3,"gift_exhale_0":1,"gift_exhale_1":2,"gift_exhale_2":3,"gift_insulate_0":1,"gift_insulate_1":2,"gift_insulate_2":3,"gift_lure_0":1,"gift_lure_1":2,"gift_lure_2":3,"gift_repel_0":1,"gift_repel_1":2,"gift_repel_2":3,"ability_veilwalker_fade":1,"ability_veilwalker_shared_veil":2,"ability_veilwalker_lost_trail":3,"ability_veilwalker_silent_passage":4,"ability_harmonic_bond_steady_note":1,"ability_harmonic_bond_shared_rhythm":2,"ability_harmonic_bond_harmonic_recovery":3,"ability_fracture_frequency_vibrating_palm":1,"ability_fracture_frequency_material_shock":2,"ability_fracture_frequency_crescendo_break":3,"ability_resonant_aegis_damping_shell":1,"ability_resonant_aegis_interference_ring":2,"ability_resonant_aegis_harmonic_guard":3,"ability_oracle_lens_life_scan":1,"ability_oracle_lens_focus_read":2,"ability_oracle_lens_dark_perception":3,"ability_vital_siphon_siphoning_touch":1,"ability_vital_siphon_absorption_shell":2,"ability_vital_siphon_feeding_wave":3,"ability_renewal_art_minor_renewal":1,"ability_renewal_art_renewing_aura":2,"ability_renewal_art_cleansing_bloom":3,"ability_bulwark_keeper_hold_line":1,"ability_bulwark_keeper_guard_circle":2,"ability_bulwark_keeper_stand_firm":3,"ability_motion_adept_quickening":1,"ability_motion_adept_flash_step":2,"ability_motion_adept_overclock":3,"ability_mirror_weaver_mirror_shell":1,"ability_mirror_weaver_rebounding_pulse":2,"ability_mirror_weaver_counterflash":3,"ability_collector_collect":1,"ability_collector_reel_in":2,"ability_collector_convergence":3,"ability_living_form_reinforced_form":1,"ability_living_form_agile_form":2,"ability_living_form_power_form":3}
colors={
"amber":("#704221","#ba7b42","#ecc176","#ffebae"),"earth":("#4a3d3b","#82726b","#bc9d7b","#f3d9b1"),
"fire":("#74282a","#cb4a24","#ff9f38","#ffe7a5"),"water":("#174563","#287dae","#58c7ed","#c5f8ff"),
"ice":("#283f70","#557fbf","#9cdbfa","#effaff"),"tao":("#1d5859","#3ca4a3","#7de8d6","#d3fff2"),
"wind":("#3a5659","#81acae","#bbe2de","#f4fffa"),"electric":("#45377c","#9271d4","#d7c8ff","#fff2b4"),
"jade":("#28532e","#53a956","#96dc77","#edffbc"),"dark":("#332649","#704e9d","#b18bdc","#ead6ff"),
"light":("#7f5e26","#c8a44c","#fae095","#fff9dc"),"gold":("#6c4828","#aa773f","#e9b969","#fff0bd")}
# New physical skills intentionally use neutral metal tones, not a magical affinity.
colors["neutral"]=("#414550","#7a818b","#bfc7cd","#f3f5f2")
colors["sound"]=("#29485d","#4e8ca4","#9cdae3","#e5ffff")
outline="#121624"
def icon(shape,pal):
 im=Image.new("RGBA",(16,16)); d=ImageDraw.Draw(im)
 shade,mid,base,hi=colors[pal]
 def poly(points):
  d.polygon(points,fill=base,outline=outline)
 def rect(box):
  d.rectangle(box,fill=base,outline=outline)
 def line(points,w=1,fill=base):
  d.line(points,fill=outline,width=w+2,joint="curve");d.line(points,fill=fill,width=w,joint="curve")
 def dot(x,y,c=hi): d.point((x,y),fill=c)
 def ring(box):
  d.ellipse(box,outline=outline,width=3);d.ellipse((box[0]+1,box[1]+1,box[2]-1,box[3]-1),outline=base,width=1)
 if shape in ["arrow","back","up","down","pull","double"]:
  pts=[(1,5),(8,5),(8,2),(14,7),(8,13),(8,9),(1,9)]
  if shape=="double": pts=[(1,3),(7,7),(1,11),(5,11),(10,7),(5,3)]
  poly(pts);d.line([(2,6),(8,6),(9,4),(12,7)],fill=hi,width=1)
  if shape=="double": poly([(8,3),(14,7),(8,11),(8,9),(11,7),(8,5)])
  if shape in ("back","pull"): im=im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
  elif shape=="up": im=im.rotate(90)
  elif shape=="down": im=im.rotate(-90)
 elif shape in ["shield","stone","wall"]:
  poly([(2,3),(7,1),(13,3),(13,8),(11,12),(7,14),(3,11),(2,8)])
  d.polygon([(4,4),(7,3),(7,12),(4,9)],fill=mid);d.line([(8,3),(11,4),(11,8),(8,12)],fill=hi)
  if shape=="stone": d.line([(8,4),(6,7),(9,8),(7,11)],fill=shade,width=1)
  if shape=="wall":
   for y in [5,8,11]:d.line([(4,y),(11,y)],fill=shade)
 elif shape=="blade":
  poly([(3,10),(10,2),(14,1),(13,5),(6,12)])
  d.line([(5,10),(12,3)],fill=hi,width=1);line([(2,8),(7,13)],1,mid);line([(4,11),(1,14)],2,shade);dot(1,14)
 elif shape=="flame":
  poly([(3,13),(1,8),(5,10),(4,6),(9,1),(8,6),(11,5),(14,10),(11,14),(6,14)])
  d.polygon([(5,12),(6,9),(8,7),(9,10),(11,12),(9,14),(6,14)],fill=mid);d.polygon([(6,12),(8,10),(9,13),(8,14)],fill=hi)
 elif shape in ["snow","star","sun"]:
  if shape=="snow":
   for a in range(0,360,60):
    x=round(7.5+6*math.cos(math.radians(a)));y=round(7.5+6*math.sin(math.radians(a)))
    line([(7,7),(x,y)],1,base)
   for a in range(0,360,60):
    x=round(7.5+4*math.cos(math.radians(a)));y=round(7.5+4*math.sin(math.radians(a)))
    dot(x,y)
   rect((6,6,9,9));dot(7,7)
  else:
   poly([(7,1),(9,5),(14,7),(9,9),(7,14),(5,9),(1,7),(5,5)])
   d.polygon([(7,3),(8,6),(12,7),(8,8),(7,12),(6,8),(3,7),(6,6)],fill=hi)
   if shape=="sun":
    for p in [(2,2),(12,2),(2,12),(12,12)]:d.point(p,fill=base)
 elif shape in ["rings","radar","echo","target"]:
  ring((1,1,14,14));ring((4,4,11,11));rect((6,6,9,9));dot(7,7)
  if shape=="radar":line([(7,7),(12,3)],1,hi)
  elif shape=="echo":d.line([(2,7),(13,7)],fill=hi)
  elif shape=="target":d.line([(7,1),(7,4)],fill=hi);d.line([(7,11),(7,14)],fill=hi)
 elif shape in ["cross","hearts"]:
  if shape=="cross":
   poly([(5,1),(10,1),(10,5),(14,5),(14,10),(10,10),(10,14),(5,14),(5,10),(1,10),(1,5),(5,5)])
   d.line([(6,2),(9,2),(9,6),(13,6)],fill=hi);d.line([(2,9),(6,9),(6,13)],fill=mid)
  else:
   poly([(1,5),(4,2),(7,4),(10,2),(14,5),(14,8),(7,14),(1,8)])
   d.line([(2,5),(4,3),(6,5)],fill=hi);d.polygon([(3,8),(7,12),(11,8),(7,10)],fill=mid)
 elif shape in ["wave","wind","feather"]:
  if shape=="wave":
   poly([(1,10),(3,6),(6,4),(9,5),(11,8),(14,7),(13,12),(8,13),(5,10)])
   d.line([(3,8),(6,5),(9,6),(11,9),(13,8)],fill=hi,width=1);d.line([(3,10),(8,12),(12,11)],fill=mid)
  elif shape=="wind":
   for pts in [[(1,5),(10,5),(12,3),(11,1)],[(1,8),(13,8),(14,10),(12,12)],[(3,11),(8,11)]]:line(pts,1,base)
   dot(9,5);dot(5,8)
  else:
   poly([(2,12),(5,5),(12,1),(14,2),(13,8),(7,12)])
   line([(1,14),(10,5)],1,shade);d.line([(6,8),(6,5),(9,4)],fill=hi);d.line([(8,8),(11,7)],fill=mid)
 elif shape in ["crystal","cube"]:
  poly([(7,1),(13,5),(13,11),(7,14),(2,11),(2,5)])
  d.polygon([(7,2),(12,5),(7,8),(3,5)],fill=hi)
  d.polygon([(3,6),(7,9),(7,13),(3,10)],fill=mid)
  d.polygon([(8,9),(12,6),(12,10),(8,13)],fill=base)
  if shape=="crystal":d.line([(7,2),(7,8),(7,13)],fill=shade)
 elif shape=="bolt":
  poly([(9,1),(2,9),(7,9),(5,14),(14,5),(9,5)])
  d.line([(8,3),(5,8),(8,8),(7,11)],fill=hi)
 elif shape in ["vial","droplet"]:
  if shape=="vial":
   rect((5,1,10,3));poly([(5,3),(10,3),(10,6),(13,9),(12,14),(3,14),(2,9),(5,6)])
   d.rectangle((4,9,11,12),fill=mid);d.line([(4,8),(4,11)],fill=hi);dot(8,11)
  else:
   poly([(7,1),(2,8),(2,11),(5,14),(10,14),(13,11),(13,8)])
   d.line([(6,4),(4,8),(4,10)],fill=hi);d.polygon([(7,13),(11,11),(12,8),(12,11),(10,13)],fill=mid)
 elif shape=="moon":
  poly([(10,1),(6,4),(6,8),(9,11),(14,10),(12,13),(7,14),(3,12),(1,8),(2,4),(5,2)])
  d.line([(5,3),(3,5),(3,8),(5,11),(8,12)],fill=hi);dot(12,4)
 elif shape in ["crescent","split","crack"]:
  if shape=="crescent":
   poly([(1,11),(4,11),(8,8),(10,5),(11,1),(14,3),(13,7),(9,12),(4,14)])
   d.line([(3,12),(7,11),(11,7),(12,4)],fill=hi)
  elif shape=="split":
   poly([(1,4),(6,1),(6,6),(5,10),(1,13)]);poly([(9,1),(14,4),(14,13),(10,10),(9,6)])
   d.line([(2,5),(5,3)],fill=hi);d.line([(10,3),(13,5)],fill=hi)
  else:
   poly([(1,5),(7,2),(14,5),(14,11),(8,14),(1,11)]);d.line([(7,3),(5,6),(8,8),(6,10),(8,13)],fill=shade,width=2);d.line([(2,5),(6,3)],fill=hi)
 elif shape in ["fist","shoulder"]:
  poly([(2,8),(2,4),(4,2),(6,3),(8,2),(10,3),(12,3),(14,6),(12,11),(9,14),(4,13)])
  d.rectangle((5,8,11,11),fill=mid);d.line([(3,4),(4,3),(6,4)],fill=hi);d.line([(7,3),(8,4),(11,4)],fill=hi)
  if shape=="shoulder":d.line([(3,10),(5,12),(9,12)],fill=hi)
 elif shape=="eye":
  poly([(1,7),(4,4),(7,3),(11,4),(14,7),(11,11),(7,12),(4,11)])
  d.ellipse((5,5,10,10),fill=outline);d.ellipse((6,6,9,9),fill=mid);dot(7,7)
 elif shape in ["cluster","scatter"]:
  for x,y in [(3,4),(10,3),(7,7),(3,11),(11,11)]:
   poly([(x,y-2),(x+2,y),(x,y+2),(x-2,y)]);dot(x,y-1)
  if shape=="cluster":rect((6,6,9,9))
 elif shape in ["chain","open","lock"]:
  if shape=="lock":
   ring((4,1,11,9));rect((2,6,13,14));d.rectangle((6,8,8,11),fill=shade);dot(3,7)
  else:
   ring((1,2,9,10));ring((6,6,14,14));line([(5,9),(10,5)],1,hi)
   if shape=="open":d.line([(11,2),(14,5)],fill=outline,width=2)
 elif shape in ["sprout","thorn"]:
  line([(7,14),(7,7),(9,4)],2,mid);poly([(7,9),(2,8),(1,3),(5,4),(8,7)]);poly([(8,7),(9,2),(14,1),(13,6)])
  d.line([(3,5),(6,7)],fill=hi);d.line([(10,4),(13,2)],fill=hi)
  if shape=="thorn":line([(7,11),(11,9)],1,hi)
 elif shape=="hourglass":
  rect((3,1,12,3));rect((3,12,12,14));poly([(4,3),(5,6),(7,8),(5,10),(4,12),(11,12),(10,10),(8,8),(10,6),(11,3)])
  d.line([(5,4),(10,4)],fill=hi);d.polygon([(7,9),(5,11),(10,11)],fill=mid)
 elif shape=="mirror":
  poly([(2,4),(5,1),(10,1),(13,4),(13,11),(10,14),(5,14),(2,11)]);d.rectangle((4,4,11,11),fill=mid);d.line([(5,10),(10,5)],fill=hi,width=2)
 elif shape in ["inward","outward"]:
  poly([(7,5),(10,7),(7,10),(5,7)])
  for a in range(0,360,90):
   u=math.cos(math.radians(a));v=math.sin(math.radians(a)); x=round(7.5+6*u);y=round(7.5+6*v); xx=round(7.5+3*u);yy=round(7.5+3*v)
   line([(x,y),(xx,yy)],1,base)
   if shape=="outward":dot(x,y)
   else:dot(xx,yy)
 elif shape=="mute":
  line([(3,5),(8,5),(11,2),(11,13),(8,10),(3,10)],1,base);line([(1,14),(14,1)],2,hi)
 elif shape=="anvil":
  poly([(1,3),(14,3),(13,6),(10,7),(9,10),(12,12),(12,14),(3,14),(3,12),(6,10),(5,7),(2,6)])
  d.line([(2,4),(12,4)],fill=hi);d.line([(4,12),(10,12)],fill=mid)
 elif shape=="pulse":
  line([(1,8),(4,8),(5,4),(7,12),(9,3),(11,8),(14,8)],1,base)
  dot(5,4);dot(9,3)
 elif shape=="barrier":
  poly([(1,5),(7,2),(14,5),(11,7),(11,11),(7,14),(3,11),(3,7)])
  d.polygon([(4,6),(7,4),(10,6),(7,7)],fill=hi)
  d.line([(7,8),(7,12)],fill=shade,width=2)
 elif shape=="steps":
  poly([(2,10),(3,7),(6,5),(8,6),(8,10),(6,12),(3,12)])
  poly([(8,5),(9,2),(12,1),(14,3),(13,7),(10,8)])
  d.line([(3,9),(6,7)],fill=hi);d.line([(10,4),(12,2)],fill=hi)
 elif shape=="breath":
  for pts in [[(1,5),(5,4),(8,5),(10,7),(14,7)],[(1,9),(5,7),(8,8),(10,11),(14,11)]]:
   line(pts,1,base)
  dot(12,7);dot(12,11)
 elif shape=="burst":
  poly([(7,1),(9,4),(13,2),(12,6),(15,7),(11,10),(13,14),(8,12),(5,15),(5,11),(1,12),(3,8),(1,4),(5,5)])
  d.polygon([(7,4),(9,6),(11,7),(8,9),(7,11),(6,8),(4,7),(6,6)],fill=hi)
 elif shape=="link":
  ring((1,2,9,10));ring((6,6,14,14));line([(5,6),(10,9)],1,hi)
  dot(3,4);dot(11,12)
 elif shape=="sword_thrust":
  line([(1,13),(4,10),(11,3)],2,base)
  poly([(9,2),(14,1),(13,6),(11,4)])
  line([(3,8),(7,12)],1,hi)
  dot(13,2)
 else: poly([(7,1),(14,7),(7,14),(1,7)]);dot(7,7)
 return im
# The original 318 tiles/manual aliases are kept byte-for-byte compatible.
# Extend artwork from the live package registry rather than hand-maintaining hundreds of IDs.
# The Java change is confined to generated lookup entries and the atlas dimensions.
registry=Path("src/main/resources/eternia/registry")
java_path=Path("src/main/java/eternia/progress/AbilityIcons.java")
java_text=java_path.read_text()
start_marker="        // BEGIN GENERATED PACKAGE ICONS"
end_marker="        // END GENERATED PACKAGE ICONS"
stem=java_text
if start_marker in stem:
 stem=re.sub(r",\n"+re.escape(start_marker)+r"\n.*?\n"+re.escape(end_marker), "", stem, flags=re.S)
assert start_marker not in stem and end_marker not in stem
base_map=dict((key,int(tile)) for key,tile in re.findall(r'Map\.entry\("([^"]+)", (\d+)\)',stem))
assert len(base_map)>=318
assert all(0<=n<len(entries) for n in base_map.values())
assert all(base_map[key]==i for i,(key,_,_) in enumerate(entries))
assert len({key for key,_,_ in entries})==len(entries)
package_catalog=json.loads((registry/"ability_packages.json").read_text())["packages"]
words={w["key"]:w for w in json.loads((registry/"words.json").read_text())}
word_palette={"Fire":"fire","Water":"water","Earth":"earth","Air":"wind","Light":"light","Ice":"ice","Sound":"sound"}
element_palette={"FIRE":"fire","ICE":"ice","WATER":"water","EARTH":"earth","WIND":"wind","LIGHT":"light","LIGHTNING":"electric","SOUND":"sound","DARK":"dark","POISON":"jade"}
status_shapes={"invisibility":"moon","speed":"steps","weakness":"crack","resistance":"shield","glowing":"eye","night_vision":"eye","regeneration":"hearts","haste":"anvil","blindness":"mute","jump_boost":"up","strength":"fist","fire_resistance":"barrier","water_breathing":"breath","dolphins_grace":"wave","slow_falling":"feather","slowness":"hourglass","mining_fatigue":"hourglass","levitation":"up","saturation":"sprout"}
family_shapes={
 "PUSH":"outward","PULL":"inward","LIFT":"up","SEVER":"blade","HASTEN":"steps","GATHER":"cluster","BIND":"chain","GUARD":"shield","GROW":"sprout","ENDURE":"stone","MEND":"cross","PURIFY":"droplet","KINDLE":"flame","FREEZE":"snow","SLOW":"hourglass","REFLECT":"mirror","REVEAL":"eye","HIDE":"moon","RESONATE":"pulse","WEAKEN":"crack","GUIDE":"star","RELEASE":"open","SEAL":"lock","SENSE":"radar","ECHO":"echo","HEAT":"sun","COOL":"snow","SHAPE":"cube","SHRINK":"inward","ABSORB":"inward","EMIT":"outward","DISPERSE":"scatter","CORRODE":"vial","SPLIT":"split","MARK":"target","DISRUPT":"bolt","SILENCE":"mute","WARD":"barrier","TEMPER":"anvil","FORTIFY":"wall","RESTORE":"hearts","BREATHE":"breath","SHELTER":"barrier","PROPEL":"arrow","UNCOVER":"eye","STILL":"hourglass","BALANCE":"mirror","CUSHION":"feather","FOCUS":"target","NOURISH":"sprout","DISSOLVE":"droplet","PIVOT":"steps","EXHALE":"breath","INSULATE":"barrier","LURE":"inward","REPEL":"outward","SURGE":"burst","ROAR":"pulse","PIERCE":"sword_thrust","THUNDER":"bolt","QUAKE":"crack","BLOOM":"sprout","GLIDE":"feather","HUNT":"target","RADIATE":"sun"
}
def package_palette(pack):
 if pack["systemus"].get("fuel","MANA")=="STAMINA":return "neutral"
 word=pack.get("sourceWord","")
 if word in ("HIDE","SILENCE"):return "dark"
 if word in ("RESONATE","ECHO","ROAR"):return "sound"
 return word_palette.get(words.get(word,{}).get("affinity"),"tao")

def skill_art(pack,skill):
 ops=skill.get("do",[])
 kinds={op[0] for op in ops}
 status=[op[1].split(":")[-1] for op in ops if op[0] in ("self","effect") and len(op)>1]
 damage=[op[2] for op in ops if op[0]=="damage" and len(op)>2]
 base=package_palette(pack)
 # Actual operation supplies the graphic; the package's theme provides the fallback.
 # Non-magical physical moves remain neutral even when an affinity exists.
 if base!="neutral" and damage:
  base=element_palette.get(damage[0],base)
 if "fire" in kinds:shape="flame"
 elif "freeze" in kinds:shape="snow"
 elif "dash" in kinds:shape="steps"
 elif "shield" in kinds:shape="barrier"
 elif "cleanse" in kinds:shape="droplet"
 elif "heal" in kinds or "selfheal" in kinds:shape="hearts"
 elif "lift" in kinds:shape="up"
 elif "gather" in kinds:shape="cluster"
 elif "forget" in kinds:shape="moon"
 elif "stamina" in kinds:shape="bolt"
 elif "damage" in kinds:
  shape={"FIRE":"flame","ICE":"snow","WATER":"wave","EARTH":"crack","WIND":"wind","LIGHT":"sun","LIGHTNING":"bolt","SOUND":"pulse"}.get(damage[0] if damage else "",family_shapes.get(pack.get("sourceWord"),"fist"))
 elif "push" in kinds:shape="inward" if any(op[0]=="push" and op[1]<0 for op in ops) else "outward"
 elif status:shape=status_shapes.get(status[0],family_shapes.get(pack.get("sourceWord"),"star"))
 else:shape=family_shapes.get(pack.get("sourceWord"),"star")
 return shape,base

generated={}
new_badges={}
def map_id(key,tile):
 if key in base_map:
  assert base_map[key]==tile,(key,base_map[key],tile)
 elif key in generated:
  assert generated[key]==tile,(key,generated[key],tile)
 else:
  generated[key]=tile
def add_tile(key,shape,pal,kind,target=None,tier=0):
 tile=len(entries)
 entries.append((key,shape,pal))
 new_badges[key]=(kind,target,tier)
 map_id(key,tile)
 return tile
def known(key):
 return base_map.get(key,generated.get(key))
for pack in package_catalog:
 skills=pack["systemus"]["skills"]
 for skill in skills:
  key=skill["id"];cast=skill.get("castId",key)
  tile=known(key)
  if tile is None:tile=known(cast)
  if tile is None:
   shape,pal=skill_art(pack,skill)
   tile=add_tile(key,shape,pal,"skill",skill.get("target"),skill.get("unlock",{}).get("tier",0))
  map_id(key,tile);map_id(cast,tile)
 if known(pack["id"]) is None:
  add_tile(pack["id"],family_shapes.get(pack.get("sourceWord"),"star"),package_palette(pack),"package")
 assert all(known(k) is not None for k in [pack["id"],*[x["id"] for x in skills],*[x.get("castId",x["id"]) for x in skills]])
assert len({key for key,_,_ in entries})==len(entries)

def overlay_badge(sprite,kind,target,tier):
 d=ImageDraw.Draw(sprite)
 # Context marks reinforce the primary silhouette, not color alone.
 # Group crest corners distinguish a package from its individual casts.
 if kind=="package":
  for x,y in ((0,0),(12,0),(0,12),(12,12)):
   d.rectangle((x,y,x+3,y+3),fill=outline)
  for pts in ([(0,3),(0,0),(3,0)],[(12,0),(15,0),(15,3)],[(0,12),(0,15),(3,15)],[(12,15),(15,15),(15,12)]):
   d.line(pts,fill="#eac27c")
  return
 # An angled three-pixel marker: self, aimed, surrounding, cone, or allies.
 d.rectangle((12,0,15,3),fill=outline)
 dots={"self":[(14,1)],"aimed":[(13,1),(14,1),(14,2)],"area":[(13,1),(14,1),(13,2),(14,2)],"cone":[(13,2),(14,1),(14,2)],"allies":[(12,1),(14,1),(13,2),(15,2)]}
 for xy in dots.get(target,[]):d.point(xy,fill="#f3e3b3")
 for n in range(min(4,tier+1)):
  d.rectangle((n*3,12,n*3+2,15),fill=outline)
  d.line((1+n*3,13,1+n*3,14),fill="#eac27c")

cols=8; rows=(len(entries)+cols-1)//cols
atlas=Image.new("RGBA",(cols*16,rows*16))
for i,(key,shape,pal) in enumerate(entries):
 sprite=icon(shape,pal)
 if key in markers:
  badge=ImageDraw.Draw(sprite)
  for n in range(markers[key]):
   badge.rectangle((n*3,12,n*3+2,15),fill="#121624")
   badge.line((1+n*3,13,1+n*3,14),fill="#eac27c")
 if key in new_badges: overlay_badge(sprite,*new_badges[key])
 atlas.alpha_composite(sprite,(i%cols*16,i//cols*16))
atlas.save(Path("tools/icon_glyphs/ability_atlas.png"),optimize=True)
# Rebuild only the generated portion; preserve every legacy ID and its old index.
stem=re.sub(r"(WIDTH = )\d+(, HEIGHT = )\d+",rf"\g<1>{atlas.width}\g<2>{atlas.height}",stem,count=1)
if generated:
 generated_lines=[f'        Map.entry("{key}", {tile})' for key,tile in generated.items()]
 block=",\n"+start_marker+"\n"+",\n".join(generated_lines)+"\n"+end_marker
 stem,n=re.subn(r'(Map\.entry\("[^"]+", \d+\))(\n    \);)',lambda m:m.group(1)+block+m.group(2),stem,count=1)
 assert n==1
java_path.write_text(stem)
print(f"{len(package_catalog)} package icons, {sum(len(p['systemus']['skills']) for p in package_catalog)} skill icons covered; {len(new_badges)} new tiles, {len(generated)} new lookup IDs")

preview=Image.new("RGB",(cols*64,rows*64),"#202632")
d=ImageDraw.Draw(preview)
for i,(key,shape,pal) in enumerate(entries):
 x=i%cols*64;y=i//cols*64
 d.rectangle((x+3,y+3,x+60,y+60),fill="#121b26",outline="#856c49")
 tile=atlas.crop((i%cols*16,i//cols*16,i%cols*16+16,i//cols*16+16)).resize((48,48),Image.Resampling.NEAREST)
 preview.paste(tile,(x+8,y+8),tile)
Path(".validation").mkdir(exist_ok=True)
preview.save(Path(".validation/ability_atlas_preview.png"))
print(f"{len(entries)} icons, {atlas.size}, {len(set(entries[i][0] for i in range(len(entries))))} unique IDs")

